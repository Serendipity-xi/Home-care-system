import cv2
import numpy as np
import math
import os
from collections import deque


class FallDetectorCV:
    def __init__(self):
        """
        初始化基于OpenCV的摔倒检测器
        """
        # 初始化背景减除器
        self.bg_subtractor = cv2.createBackgroundSubtractorMOG2(
            detectShadows=True, varThreshold=50, history=500
        )

        # 检测参数
        self.min_contour_area = 2000  # 最小轮廓面积
        self.fall_aspect_ratio_threshold = 1.5  # 宽高比阈值
        self.fall_angle_threshold = 45  # 角度阈值
        self.fall_centroid_threshold = 0.7  # 质心位置阈值

        # 连续帧检测
        self.fall_frame_count = 0
        self.fall_frame_threshold = 8  # 连续N帧检测到摔倒才确认
        self.normal_frame_threshold = 15  # 连续N帧正常才取消摔倒状态

        # 历史数据存储
        self.centroid_history = deque(maxlen=30)
        self.aspect_ratio_history = deque(maxlen=10)
        self.angle_history = deque(maxlen=10)

        # 人体检测分类器
        self.hog = cv2.HOGDescriptor()
        self.hog.setSVMDetector(cv2.HOGDescriptor_getDefaultPeopleDetector())

        # Haar分类器（备用方案）
        try:
            cascade_path = cv2.data.haarcascades + 'haarcascade_fullbody.xml'
            self.body_cascade = cv2.CascadeClassifier(cascade_path)
            self.use_cascade = True
        except:
            self.use_cascade = False
            print("警告: 无法加载人体检测分类器，将仅使用运动检测")

    def preprocess_frame(self, frame):
        """预处理帧"""
        # 高斯模糊减噪
        blurred = cv2.GaussianBlur(frame, (5, 5), 0)
        return blurred

    def detect_motion(self, frame):
        """使用背景减除检测运动区域"""
        # 背景减除
        fg_mask = self.bg_subtractor.apply(frame)

        # 形态学操作去噪
        kernel = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
        fg_mask = cv2.morphologyEx(fg_mask, cv2.MORPH_OPEN, kernel)
        fg_mask = cv2.morphologyEx(fg_mask, cv2.MORPH_CLOSE, kernel)

        # 膨胀操作连接分离的区域
        kernel = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (10, 10))
        fg_mask = cv2.dilate(fg_mask, kernel, iterations=2)

        return fg_mask

    def detect_people_hog(self, frame):
        """使用HOG检测人体"""
        try:
            # 检测人体
            boxes, weights = self.hog.detectMultiScale(
                frame, winStride=(8, 8), padding=(32, 32), scale=1.05
            )

            # 非极大值抑制
            boxes = np.array([[x, y, x + w, y + h] for (x, y, w, h) in boxes])
            pick = self.non_max_suppression(boxes, weights, 0.3)

            return [(box[0], box[1], box[2] - box[0], box[3] - box[1]) for box in pick]
        except:
            return []

    def non_max_suppression(self, boxes, scores, threshold):
        """非极大值抑制"""
        if len(boxes) == 0:
            return []

        # 如果边界框是整数，转换为浮点数
        if boxes.dtype.kind == "i":
            boxes = boxes.astype("float")

        # 初始化选中的索引列表
        pick = []

        # 获取边界框坐标
        x1 = boxes[:, 0]
        y1 = boxes[:, 1]
        x2 = boxes[:, 2]
        y2 = boxes[:, 3]

        # 计算面积并按分数排序
        area = (x2 - x1 + 1) * (y2 - y1 + 1)
        idxs = np.argsort(scores)

        while len(idxs) > 0:
            last = len(idxs) - 1
            i = idxs[last]
            pick.append(i)

            # 找到重叠区域
            xx1 = np.maximum(x1[i], x1[idxs[:last]])
            yy1 = np.maximum(y1[i], y1[idxs[:last]])
            xx2 = np.minimum(x2[i], x2[idxs[:last]])
            yy2 = np.minimum(y2[i], y2[idxs[:last]])

            # 计算重叠区域的宽度和高度
            w = np.maximum(0, xx2 - xx1 + 1)
            h = np.maximum(0, yy2 - yy1 + 1)

            # 计算重叠比率
            overlap = (w * h) / area[idxs[:last]]

            # 删除重叠比率大于阈值的索引
            idxs = np.delete(idxs, np.concatenate(([last], np.where(overlap > threshold)[0])))

        return boxes[pick].astype("int")

    def find_largest_contour(self, mask):
        """找到最大的轮廓（假设为人体）"""
        contours, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)

        if not contours:
            return None

        # 过滤小轮廓
        valid_contours = [c for c in contours if cv2.contourArea(c) > self.min_contour_area]

        if not valid_contours:
            return None

        # 返回最大轮廓
        return max(valid_contours, key=cv2.contourArea)

    def calculate_contour_features(self, contour):
        """计算轮廓特征"""
        # 边界矩形
        x, y, w, h = cv2.boundingRect(contour)

        # 宽高比
        aspect_ratio = w / h if h > 0 else 0

        # 轮廓面积
        area = cv2.contourArea(contour)

        # 矩形面积
        rect_area = w * h

        # 充满度（轮廓面积与边界矩形面积的比值）
        extent = area / rect_area if rect_area > 0 else 0

        # 质心
        M = cv2.moments(contour)
        if M['m00'] != 0:
            cx = int(M['m10'] / M['m00'])
            cy = int(M['m01'] / M['m00'])
        else:
            cx, cy = x + w // 2, y + h // 2

        # 最小外接矩形
        rect = cv2.minAreaRect(contour)
        box = cv2.boxPoints(rect)
        box = np.array(box, dtype=np.int32)

        # 计算最小外接矩形的角度
        angle = rect[2]
        if rect[1][0] < rect[1][1]:  # 宽 < 高
            angle = angle + 90

        return {
            'bbox': (x, y, w, h),
            'aspect_ratio': aspect_ratio,
            'area': area,
            'extent': extent,
            'centroid': (cx, cy),
            'angle': angle,
            'min_rect': box
        }

    def analyze_motion_pattern(self, features):
        """分析运动模式"""
        if not features:
            return False

        centroid = features['centroid']
        aspect_ratio = features['aspect_ratio']
        angle = abs(features['angle'])

        # 更新历史数据
        self.centroid_history.append(centroid)
        self.aspect_ratio_history.append(aspect_ratio)
        self.angle_history.append(angle)

        # 计算垂直位置变化（摔倒时质心会下降）
        vertical_movement = 0
        if len(self.centroid_history) >= 10:
            recent_y = [c[1] for c in list(self.centroid_history)[-5:]]
            earlier_y = [c[1] for c in list(self.centroid_history)[-10:-5]]
            vertical_movement = np.mean(recent_y) - np.mean(earlier_y)

        # 检测摔倒的多个指标
        fall_indicators = 0

        # 1. 宽高比检测（人体变成水平状态）
        if aspect_ratio > self.fall_aspect_ratio_threshold:
            fall_indicators += 1

        # 2. 角度检测（身体倾斜）
        if angle < self.fall_angle_threshold or angle > (90 - self.fall_angle_threshold):
            fall_indicators += 1

        # 3. 垂直位置变化（质心下降）
        if vertical_movement > 20:  # 质心明显下降
            fall_indicators += 1

        # 4. 宽高比突变检测
        if len(self.aspect_ratio_history) >= 5:
            recent_ratios = list(self.aspect_ratio_history)[-5:]
            if max(recent_ratios) - min(recent_ratios) > 0.8:  # 宽高比剧烈变化
                fall_indicators += 1

        return fall_indicators >= 2  # 至少满足2个指标

    def draw_analysis(self, frame, features, fall_detected):
        """绘制分析结果"""
        if not features:
            return frame

        # 选择颜色
        color = (0, 0, 255) if fall_detected else (0, 255, 0)  # 红色：摔倒，绿色：正常

        # 绘制边界矩形
        x, y, w, h = features['bbox']
        cv2.rectangle(frame, (x, y), (x + w, y + h), color, 2)

        # 绘制最小外接矩形
        cv2.drawContours(frame, [features['min_rect']], 0, color, 2)

        # 绘制质心
        cx, cy = features['centroid']
        cv2.circle(frame, (cx, cy), 5, color, -1)

        # 显示特征信息
        info_text = [
            f"Aspect Ratio: {features['aspect_ratio']:.2f}",
            f"Angle: {features['angle']:.1f}°",
            f"Area: {int(features['area'])}",
            f"Extent: {features['extent']:.2f}"
        ]

        y_offset = 30
        for i, text in enumerate(info_text):
            cv2.putText(frame, text, (10, y_offset + i * 25),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.6, (255, 255, 255), 2)

        return frame

    def process_video(self, video_filename, output_filename=None, show_video=True):
        """
        处理视频文件进行摔倒检测

        Args:
            video_filename: 输入视频文件名（在当前目录下）
            output_filename: 输出视频文件名（可选）
            show_video: 是否显示实时视频
        """
        # 检查视频文件是否存在
        if not os.path.exists(video_filename):
            print(f"错误: 找不到视频文件 '{video_filename}'")
            print(f"请确保视频文件在当前目录: {os.getcwd()}")
            return

        cap = cv2.VideoCapture(video_filename)

        if not cap.isOpened():
            print(f"无法打开视频文件: {video_filename}")
            return

        # 获取视频属性
        fps = int(cap.get(cv2.CAP_PROP_FPS))
        width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))

        print(f"视频信息:")
        print(f"  文件: {video_filename}")
        print(f"  分辨率: {width}x{height}")
        print(f"  帧率: {fps} FPS")
        print(f"  总帧数: {total_frames}")

        # 设置输出视频编写器
        out = None
        if output_filename:
            fourcc = cv2.VideoWriter_fourcc(*'mp4v')
            out = cv2.VideoWriter(output_filename, fourcc, fps, (width, height))
            print(f"  输出文件: {output_filename}")

        frame_count = 0
        fall_detected_frames = []
        current_fall_state = False

        print("\n开始处理视频...")
        if show_video:
            print("按 'q' 键退出, 按 's' 键保存当前帧")

        while True:
            ret, frame = cap.read()
            if not ret:
                break

            frame_count += 1

            # 预处理
            processed_frame = self.preprocess_frame(frame)

            # 检测运动区域
            motion_mask = self.detect_motion(processed_frame)

            # 找到最大轮廓
            largest_contour = self.find_largest_contour(motion_mask)

            fall_detected = False
            features = None

            if largest_contour is not None:
                # 计算轮廓特征
                features = self.calculate_contour_features(largest_contour)

                # 分析运动模式
                fall_detected = self.analyze_motion_pattern(features)

            # 更新摔倒状态（需要连续检测多帧）
            if fall_detected:
                self.fall_frame_count += 1
                if self.fall_frame_count >= self.fall_frame_threshold:
                    current_fall_state = True
            else:
                if self.fall_frame_count > 0:
                    self.fall_frame_count -= 1
                if self.fall_frame_count <= -self.normal_frame_threshold:
                    current_fall_state = False
                    self.fall_frame_count = 0

            # 绘制分析结果
            result_frame = self.draw_analysis(frame.copy(), features, current_fall_state)

            # 添加状态信息
            status_text = "摔倒检测!" if current_fall_state else "正常状态"
            status_color = (0, 0, 255) if current_fall_state else (0, 255, 0)
            cv2.putText(result_frame, status_text, (width - 200, 50),
                        cv2.FONT_HERSHEY_SIMPLEX, 1, status_color, 2)

            # 添加进度信息
            progress = (frame_count / total_frames) * 100
            cv2.putText(result_frame, f"Frame: {frame_count}/{total_frames} ({progress:.1f}%)",
                        (10, height - 20), cv2.FONT_HERSHEY_SIMPLEX, 0.6, (255, 255, 255), 2)

            if current_fall_state and frame_count not in fall_detected_frames:
                fall_detected_frames.append(frame_count)
                cv2.putText(result_frame, "WARNING: FALL DETECTED!", (50, 150),
                            cv2.FONT_HERSHEY_SIMPLEX, 1.2, (0, 0, 255), 3)

            # 保存输出视频
            if out is not None:
                out.write(result_frame)

            # 显示视频
            if show_video:
                # 创建显示窗口（包含原始帧和运动检测结果）
                display_frame = result_frame

                # 可选：显示运动检测掩码
                if motion_mask is not None:
                    mask_colored = cv2.applyColorMap(motion_mask, cv2.COLORMAP_JET)
                    mask_resized = cv2.resize(mask_colored, (width // 4, height // 4))
                    display_frame[10:10 + height // 4, width - width // 4 - 10:width - 10] = mask_resized

                cv2.imshow('Fall Detection System', display_frame)

                key = cv2.waitKey(1) & 0xFF
                if key == ord('q'):
                    break
                elif key == ord('s'):  # 保存当前帧
                    cv2.imwrite(f'frame_{frame_count}.jpg', result_frame)
                    print(f"已保存帧 {frame_count}")

            # 显示进度（每100帧）
            if frame_count % 100 == 0:
                print(f"处理进度: {frame_count}/{total_frames} ({progress:.1f}%)")

        # 清理资源
        cap.release()
        if out is not None:
            out.release()
        cv2.destroyAllWindows()

        # 输出检测结果
        print(f"\n=== 处理完成 ===")
        print(f"总帧数: {total_frames}")
        print(f"处理帧数: {frame_count}")
        if fall_detected_frames:
            print(f"检测到摔倒的帧: {len(fall_detected_frames)} 帧")
            print(f"摔倒发生时间点: {[f'{f / fps:.2f}s' for f in fall_detected_frames[:10]]}")  # 显示前10个
            if len(fall_detected_frames) > 10:
                print(f"... 还有 {len(fall_detected_frames) - 10} 个时间点")
        else:
            print("未检测到摔倒行为")

    def process_camera(self, camera_id=0):
        """实时摄像头摔倒检测"""
        cap = cv2.VideoCapture(camera_id)

        if not cap.isOpened():
            print(f"无法打开摄像头: {camera_id}")
            return

        print("实时摔倒检测启动...")
        print("按 'q' 键退出, 按 'r' 键重置背景模型")

        while True:
            ret, frame = cap.read()
            if not ret:
                break

            # 预处理
            processed_frame = self.preprocess_frame(frame)

            # 检测运动区域
            motion_mask = self.detect_motion(processed_frame)

            # 找到最大轮廓
            largest_contour = self.find_largest_contour(motion_mask)

            fall_detected = False
            features = None

            if largest_contour is not None:
                # 计算轮廓特征
                features = self.calculate_contour_features(largest_contour)

                # 分析运动模式
                fall_detected = self.analyze_motion_pattern(features)

            # 更新摔倒状态
            if fall_detected:
                self.fall_frame_count += 1
                if self.fall_frame_count >= self.fall_frame_threshold:
                    current_fall_state = True
            else:
                if self.fall_frame_count > 0:
                    self.fall_frame_count -= 1
                if self.fall_frame_count <= 0:
                    current_fall_state = False

            # 绘制分析结果
            result_frame = self.draw_analysis(frame.copy(), features, current_fall_state)

            # 添加状态信息
            status_text = "摔倒检测!" if current_fall_state else "正常状态"
            status_color = (0, 0, 255) if current_fall_state else (0, 255, 0)
            cv2.putText(result_frame, status_text, (30, 50),
                        cv2.FONT_HERSHEY_SIMPLEX, 1.5, status_color, 3)

            if current_fall_state:
                cv2.putText(result_frame, "WARNING: FALL DETECTED!", (30, 100),
                            cv2.FONT_HERSHEY_SIMPLEX, 1, (0, 0, 255), 3)

            cv2.imshow('Real-time Fall Detection', result_frame)

            key = cv2.waitKey(1) & 0xFF
            if key == ord('q'):
                break
            elif key == ord('r'):  # 重置背景模型
                self.bg_subtractor = cv2.createBackgroundSubtractorMOG2(
                    detectShadows=True, varThreshold=50, history=500
                )
                print("背景模型已重置")

        cap.release()
        cv2.destroyAllWindows()


def main():
    """主函数"""
    detector = FallDetectorCV()

    print("=== 基于OpenCV的人体摔倒检测系统 ===")
    print("1. 视频文件检测")
    print("2. 实时摄像头检测")

    choice = input("请选择模式 (1/2): ").strip()

    if choice == '1':
        # 视频文件检测
        print("\n当前目录下的视频文件:")
        video_extensions = ['.mp4', '.avi', '.mov', '.mkv', '.wmv', '.flv']
        video_files = [f for f in os.listdir('.') if any(f.lower().endswith(ext) for ext in video_extensions)]

        if video_files:
            for i, filename in enumerate(video_files, 1):
                print(f"  {i}. {filename}")

            try:
                file_choice = int(input("请选择视频文件编号: ")) - 1
                if 0 <= file_choice < len(video_files):
                    video_filename = video_files[file_choice]
                else:
                    print("无效选择，使用第一个视频文件")
                    video_filename = video_files[0]
            except ValueError:
                print("输入无效，使用第一个视频文件")
                video_filename = video_files[0]
        else:
            video_filename = input("未找到视频文件，请输入视频文件名: ").strip()

        # 询问是否保存输出视频
        save_output = input("是否保存处理后的视频? (y/n): ").strip().lower() == 'y'
        output_filename = None
        if save_output:
            base_name = os.path.splitext(video_filename)[0]
            output_filename = f"{base_name}_fall_detection.mp4"

        # 开始处理
        detector.process_video(video_filename, output_filename)

    elif choice == '2':
        # 实时摄像头检测
        camera_id = 0
        try:
            camera_input = input("摄像头ID (默认0): ").strip()
            if camera_input:
                camera_id = int(camera_input)
        except ValueError:
            camera_id = 0

        detector.process_camera(camera_id)

    else:
        print("无效选择")


if __name__ == "__main__":
    main()

