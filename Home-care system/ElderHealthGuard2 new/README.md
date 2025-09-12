# 老年健康监护项目功能架构文档

## 项目概述
该项目是一个老年健康监护应用，主要功能包括健康数据监测、报告生成、AI健康建议、用户信息管理等，旨在为老年人提供健康管理服务，帮助监护人实时了解老年人的健康状况。

## 功能架构总览
项目采用MVVM架构模式，基于Android平台开发，主要包含以下核心模块：
- 基础框架模块（应用入口、基础组件）
- 健康数据管理模块
- UI界面模块（各功能页面）
- 网络通信模块
- 数据模型模块

## 核心文件功能说明

### 1. 应用入口与基础框架

#### `ElderHealthApp.java`
- 应用全局入口类，继承自Application
- 负责初始化应用级资源，创建通知渠道（用于推送健康告警等通知）
- 维护应用单例实例，提供全局上下文访问

#### `MainActivity.java`
- 应用主活动，作为所有Fragment的容器
- 管理底部导航栏（NavigationBar）的切换逻辑
- 实现Fragment之间的跳转与返回栈管理
- 初始化网络管理器（NetworkManager）和MQTT管理器（MqttManager）
- 提供AI助手入口按钮（悬浮按钮）的初始化与点击事件处理

### 2. 网络通信模块

#### `ApiConfig.java`
- 集中管理所有网络相关配置
- 定义基础URL（REST API、MQTT服务器、WebSocket）
- 声明API端点路径（登录、注册、健康数据、告警等）
- 定义MQTT主题和WebSocket事件类型
- 作为网络请求的配置中心，便于统一维护和修改

### 3. 数据模型模块

#### `User.java`
- 用户数据模型，使用Room注解定义为数据库实体
- 存储用户基本信息：姓名、电话、年龄、性别、地址等
- 包含紧急联系人信息和医疗历史记录
- 提供完整的getter和setter方法，支持数据持久化

#### `HealthData.java`
- 健康数据模型，记录单次健康监测数据
- 包含时间戳字段（默认使用当前时间）
- 用于存储心率、步数、睡眠等健康指标数据
- 作为健康数据采集和展示的基础模型

#### `AiSuggestion.java`
- AI建议数据模型，存储AI生成的健康建议
- 包含建议名称和关联颜色属性
- 用于分类和展示不同优先级的健康建议

#### `AiSuggestionTemplate.java`
- AI建议模板模型，提供建议内容的模板结构
- 包含建议标题、内容模板、类型和优先级
- 用于生成标准化的AI健康建议

### 4. UI界面模块 - 报告相关

#### `WeeklyReportFragment.java`
- 周报告碎片，展示一周健康数据统计
- 实现周选择器（MaterialDatePicker），支持选择不同周
- 计算并展示所选周的起始日期（周一至周日）
- 提供每日数据按钮，支持查看单日详情
- 加载并展示周健康数据（模拟实现）

#### `DailyReportFragment.java`
- 日报告碎片，展示单日健康数据详情
- 实时更新当前日期时间（每秒刷新）
- 展示关键健康指标卡片（平均心率、最大心率等）
- 使用RecyclerView展示小时级健康数据列表
- 计算并展示健康数据统计摘要

#### `HealthAssessmentFragment.java`
- 健康评估碎片，展示综合健康评分
- 使用环形进度条展示健康得分（0-100）
- 根据不同分数区间（优秀、良好、一般、需关注）展示对应颜色和描述
- 提供针对性的健康建议
- 实现DP到PX的单位转换工具方法

### 5. UI界面模块 - 其他功能

#### `ProfileFragment.java`
- 个人资料碎片，管理用户信息
- 支持头像设置（拍照或从相册选择）
- 展示和编辑个人基本信息
- 管理紧急联系人信息
- 展示健康档案摘要
- 提供退出登录功能

#### `AiSuggestionFragment.java`
- AI健康建议碎片，展示AI生成的健康指导
- 维护建议模板库，支持随机生成多样化建议
- 展示健康评分和异常记录统计
- 提供建议刷新功能
- 支持跳转到健康报告和告警页面

## 模块间关系
1. **数据流向**：网络模块（ApiConfig）获取数据 → 数据模型（User/HealthData等）存储数据 → UI模块（各Fragment）展示数据
2. **界面导航**：MainActivity作为容器管理所有Fragment的切换，通过底部导航栏和按钮实现页面跳转
3. **功能协作**：健康数据由DailyReportFragment和WeeklyReportFragment展示，AiSuggestionFragment基于这些数据提供AI建议，ProfileFragment管理用户基础信息

## 核心功能流程
1. 用户登录后进入MainActivity，默认显示首页
2. 通过底部导航切换到不同功能模块
3. 健康数据通过网络模块获取并存储到数据模型
4. 报告模块展示历史健康数据，评估模块提供健康评分
5. AI模块基于健康数据生成个性化建议
6. 个人资料模块管理用户信息和偏好设置

该架构实现了功能模块化和关注点分离，便于后续维护和扩展新功能。

# 老年健康健康监护应用 AndroidManifest.xml 文档

## 一、清单文件概述
`AndroidManifest.xml` 是老年健康监护应用的核心配置文件，用于声明应用的基本信息、所需权限、组件注册及系统交互规则，是应用与Android系统通信的重要桥梁。

## 二、权限声明

### 1. 位置相关权限
- `ACCESS_FINE_LOCATION`：获取精确位置信息
- `ACCESS_COARSE_LOCATION`：获取粗略位置信息
- *用途*：用于定位老年人位置以保障安全，或结合位置提供本地化健康服务

### 2. 网络相关权限
- `INTERNET`：允许应用访问网络
- `ACCESS_NETWORK_STATE`：获取网络连接状态
- `ACCESS_WIFI_STATE`：获取WiFi连接状态
- *用途*：支持健康数据上传、AI建议获取、远程监护等网络功能

### 3. 相机权限
- `CAMERA`：允许访问相机
- 配套声明：`<uses-feature android:name="android.hardware.camera" android:required="false" />`
- *用途*：支持用户头像拍摄、健康相关图像采集（如证件照）

### 4. 电话权限
- `CALL_PHONE`：允许直接拨打电话
- 配套声明：`<uses-feature android:name="android.hardware.telephony" android:required="false" />`
- *用途*：支持紧急联系人一键呼叫功能（对应`MonitorFragment`中的紧急呼叫功能）

### 5. 存储权限
- `READ_EXTERNAL_STORAGE`：读取外部存储（适用于Android 12及以下）
- `READ_MEDIA_IMAGES`/`READ_MEDIA_VIDEO`/`READ_MEDIA_AUDIO`：读取媒体文件（适用于Android 13+）
- *用途*：支持从相册选择头像、读取健康记录相关文件

### 6. 设备相关权限
- `VIBRATE`：允许设备震动（用于通知提醒）
- `WAKE_LOCK`：保持设备唤醒（确保健康监测服务运行）
- `FOREGROUND_SERVICE`：允许前台服务（保障健康监测持续运行）
- `POST_NOTIFICATIONS`：发送通知（推送健康告警、用药提醒等）

## 三、包可见性声明（Android 11+）
通过`<queries>`标签声明应用需要交互的外部组件：
- 相机功能：`android.media.action.IMAGE_CAPTURE`
- 图片选择：`android.intent.action.PICK`（图像类型）
- 拨号功能：`android.intent.action.DIAL`
- 网络访问：`android.intent.action.VIEW`（HTTPS协议）
- *作用*：适配Android 11及以上的包可见性限制，确保应用能正常调用系统功能

## 四、应用配置
- **应用类**：`android:name=".ElderHealthApp"`（自定义Application类，负责全局初始化）
- **主题**：`android:theme="@style/Theme.ElderHealthGuard"`
- **网络安全**：`android:networkSecurityConfig="@xml/network_security_config"`
- **明文流量**：`android:usesCleartextTraffic="true"`（允许HTTP通信）
- **旧版存储兼容**：通过meta-data启用`android.enable_request_legacy_external_storage`

## 五、组件注册

### 1. 活动（Activity）
- **主活动**：`MainActivity`（应用入口，声明为LAUNCHER）
  - 支持返回键：`android:enableOnBackInvokedCallback="true"`
- **个人资料编辑**：`EditProfileActivity`
- **健康记录管理**：`HealthRecordActivity`
- *共性*：所有活动均启用返回键回调，提升用户体验

### 2. 服务（Service）
- `HealthMonitorService`：健康监测服务（前台服务，持续监测健康数据）
- `WebSocketService`：WebSocket通信服务（实时数据传输）
- `MqttService`：MQTT协议服务（设备数据通信，如ESP32设备数据接收）
- `org.eclipse.paho.android.service.MqttService`：第三方MQTT服务依赖

### 3. 内容提供者（Provider）
- `FileProvider`：文件共享组件
  - 用于安全地在应用间共享文件（如相机拍摄的头像图片）
  - 配置路径：`@xml/file_paths`

## 六、元数据（Meta-data）
- 位置服务API密钥：`com.google.android.geo.API_KEY`（用于地图服务集成）（目前未实现）
- 存储兼容模式：`android.enable_request_legacy_external_storage`

## 七、与应用功能的关联
1. **紧急呼叫功能**：依赖`CALL_PHONE`权限和拨号相关intent查询
2. **健康数据采集**：依赖网络权限与MQTT服务接收ESP32设备数据
3. **用户头像设置**：依赖相机/存储权限及文件提供者
4. **健康监测**：依赖前台服务权限与唤醒锁权限
5. **通知提醒**：依赖`POST_NOTIFICATIONS`权限
6. **AI建议生成**：依赖网络权限获取数据和生成建议

该清单文件完整配置了应用所需的系统资源访问权限和组件信息，确保健康监护核心功能（如实时监测、紧急呼叫、数据同步）正常运行。
