// 测试成功
//#include <HardwareSerial.h>
#include "UTF8ToGB2312.h"
#include <Adafruit_MPU6050.h>
#include <Adafruit_Sensor.h>
#include <Wire.h>
//
#define Serialtts_TX 16
#define Serialtts_RX 17
#define led_pin 40
#define key 38
//步进电机
#define FREQ        1000    // 频率
#define CHANNEL     0       // 通道
#define RESOLUTION  8       // 分辨率
#define stepper         36     // 脉冲引脚
#define dir 35
#define en 37
#define led_read 10
#define curtain 9
#define motor_read 11
#define freebuffer 5
#define error_led 46
uint8_t motor_state;
uint8_t pre_state;
uint8_t led_state;
uint8_t led_pre;

uint8_t state,prestate=0;
uint8_t led=1;

//陀螺仪
Adafruit_MPU6050 mpu;
float pitch = 0.0;
float roll = 0.0;
float yaw = 0.0;

// 时间跟踪
unsigned long prevTime = 0;

// 传感器融合系数
const float alpha = 0.96;

//HardwareSerial Serialtts(1); // 使用UART1进行TTS通信

void sendTTSMessage(const String &message);
void key_scan(void);

void setup() {
//  Serial1.begin(115200, SERIAL_8N1, Serialtts_TX, Serialtts_RX);
  Serial.begin(115200);
  pinMode(led_pin,OUTPUT);
  pinMode(key,INPUT_PULLUP);
  pinMode(dir,OUTPUT);
  pinMode(en,OUTPUT);
  pinMode(led_read,INPUT_PULLUP);
  pinMode(freebuffer,OUTPUT);
  pinMode(curtain,INPUT_PULLUP);
  pinMode(motor_read,INPUT_PULLUP);
  pinMode(error_led,OUTPUT);
  ledcSetup(CHANNEL, FREQ, RESOLUTION); // 设置通道
  ledcAttachPin(stepper, CHANNEL);          // 将通道与对应的引脚连接
  digitalWrite(en,HIGH);
  digitalWrite(dir,LOW);
  digitalWrite(freebuffer,HIGH);
  digitalWrite(error_led,HIGH);
  ledcWrite(CHANNEL, 128);

  if (!Serial1) {
    Serial.println("Invalid HardwareSerial pin configuration, check config");
    while (1) {
      delay(1000);
    }
  }
  Wire.begin(1,2);
 
  Serial.println("\nMPU6050 三轴角度读取程序");
  Serial.println("------------------------");

  // 初始化MPU6050
  if (!mpu.begin()) {
    Serial.println("无法找到MPU6050芯片！");
    while (1) {
      delay(10);
    }
  }
  Serial.println("MPU6050初始化成功！");

  // 配置MPU6050参数
  mpu.setAccelerometerRange(MPU6050_RANGE_8_G);
  mpu.setGyroRange(MPU6050_RANGE_500_DEG);
  mpu.setFilterBandwidth(MPU6050_BAND_21_HZ);
  Serial.println();
  delay(100);
}



void loop() {
  // Do nothing
  key_scan();

  led_state = digitalRead(led_read);
  motor_state = digitalRead(curtain);

  if(motor_state != pre_state)
  {
    motor_proc(motor_state);
    Serial.println(motor_state);
  }

  if(led_state != led_pre)
    led = led_state;
  
  sensors_event_t a, g, temp;
  mpu.getEvent(&a, &g, &temp);

  // 计算时间间隔（秒）
  unsigned long currentTime = micros();
  float dt = (currentTime - prevTime) / 1000000.0;
  prevTime = currentTime;

  // 使用加速度计计算俯仰角和横滚角
  float pitchAcc = atan2(a.acceleration.y, sqrt(a.acceleration.x * a.acceleration.x + a.acceleration.z * a.acceleration.z)) * 180 / PI;
  float rollAcc = atan2(-a.acceleration.x, a.acceleration.z) * 180 / PI;

  // 使用陀螺仪数据计算角度变化
  float pitchGyro = pitch + g.gyro.y * dt;
  float rollGyro = roll + g.gyro.x * dt;
  float yawGyro = yaw + g.gyro.z * dt;

  // 互补滤波融合数据
  pitch = alpha * pitchGyro + (1 - alpha) * pitchAcc;
  roll = alpha * rollGyro + (1 - alpha) * rollAcc;
  yaw = yawGyro; // 偏航角仅使用陀螺仪（无磁力计校正）

  if(pitch<-10 || roll<-10){
    digitalWrite(freebuffer,LOW);
    digitalWrite(error_led,LOW);
  }
   else{
    digitalWrite(freebuffer,HIGH);
    digitalWrite(error_led,HIGH);
   }

  // 串口输出角度数据
//  Serial.print("Pitch: ");
//  Serial.print(pitch, 1); // 保留1位小数
//  Serial.print("°\tRoll: ");
//  Serial.print(roll, 1);
//  Serial.print("°\tYaw: ");
//  Serial.print(yaw, 1);
//  Serial.println("°");

  digitalWrite(led_pin,led);

  pre_state = motor_state;
  led_pre = led_state;

  // 控制采样率 - 约100Hz
  delay(10);
}

void motor_proc(uint8_t state)
{
  digitalWrite(en,LOW);
  digitalWrite(dir,state);
  delay(2000);
  digitalWrite(en,HIGH);
}

void key_scan(void)
{
  state=digitalRead(key);
  if(state==1&&prestate==0)
    led=!led;
  prestate=state;
}
