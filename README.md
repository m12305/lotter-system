# Lottery System

基于 Spring Boot 3 的抽奖系统，支持创建抽奖活动、管理奖品、用户报名、执行抽奖并通过短信和邮件通知中奖者。

## 技术栈

| 分类 | 技术 |
|------|------|
| 语言 | Java 17 |
| 框架 | Spring Boot 3.5.12 |
| 构建 | Maven |
| 数据库 | MySQL 8 + MyBatis-Plus 3.5.5 |
| 缓存 | Redis (Lettuce) |
| 消息队列 | RabbitMQ (Direct Exchange + 死信队列) |
| 认证 | JWT (HMAC-SHA256) |
| 邮件 | Spring Boot Starter Mail (QQ SMTP) |
| 短信 | 阿里云短信服务 |
| 工具库 | Hutool 5.8.25, Lombok, Jackson |

## 功能模块

- **用户管理** — 注册、登录（密码 / 短信验证码），敏感信息 AES 加密存储，SHA-256 密码哈希
- **奖品管理** — 创建奖品（支持图片上传），分页查询奖品列表
- **活动管理** — 创建抽奖活动（关联奖品和参与用户），活动详情 Redis 缓存
- **抽奖执行** — 异步抽奖（RabbitMQ），状态机驱动活动/奖品/用户状态流转，支持失败回滚
- **中奖通知** — 异步发送短信和邮件通知中奖者
- **中奖记录** — 查询中奖名单，Redis 缓存 + 数据库持久化

## API 接口

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/user/register` | 用户注册 | 否 |
| POST | `/user/sendSMSCode` | 发送短信验证码 | 否 |
| POST | `/user/login` | 用户登录（密码/验证码） | 否 |
| POST | `/prize/create` | 创建奖品 | 是 |
| POST | `/prize/getList` | 奖品列表（分页） | 是 |
| POST | `/activity/create` | 创建抽奖活动 | 是 |
| POST | `/activity/find-list` | 活动列表（分页） | 是 |
| POST | `/activity/get-detail` | 活动详情 | 是 |
| POST | `/draw-prize` | 执行抽奖 | 是 |
| POST | `/show-winningRecords` | 查询中奖记录 | 是 |

## 快速开始

### 环境要求

- JDK 17+
- MySQL 8.0+
- Redis
- RabbitMQ
- Maven 3.6+

### 数据库初始化

```sql
CREATE DATABASE lottery_system DEFAULT CHARACTER SET utf8mb4;
```

项目启动后 MyBatis-Plus 会根据实体类自动建表（需确保 `mybatis-plus.global-config.db-config.table-format` 配置正确）。

### 配置文件

编辑 `src/main/resources/application-dev.properties`：

```properties
# MySQL
spring.datasource.url=jdbc:mysql://localhost:3306/lottery_system
spring.datasource.username=root
spring.datasource.password=your_password

# Redis
spring.redis.host=localhost
spring.redis.port=6379

# RabbitMQ
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest

# QQ 邮箱（中奖通知）
spring.mail.username=your_email@qq.com
spring.mail.password=your_smtp_code

# 阿里云短信（注册验证码 + 中奖通知）
aliyun.sms.access-key-id=your_key
aliyun.sms.access-key-secret=your_secret
```

### 启动项目

```bash
# 开发环境
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 生产环境
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

### 使用流程

1. **注册用户** — `POST /user/register`，创建管理员的参与用户
2. **创建奖品** — `POST /prize/create`，上传奖品图片和信息
3. **创建活动** — `POST /activity/create`，关联奖品（设置等级和数量）和参与用户
4. **执行抽奖** — `POST /draw-prize`，提交中奖名单，系统异步处理并通知中奖者
5. **查看结果** — `POST /show-winningRecords`，查询中奖记录

## 项目结构

```
src/main/java/com/example/lotterysystem/
├── LotterySystemApplication.java    # 启动类
├── Common/
│   ├── Config/                      # Spring 配置（MVC、RabbitMQ、线程池、分页）
│   ├── converter/                   # HTTP 消息转换器
│   ├── enums/                       # 枚举（活动状态、奖品等级等）
│   ├── Exception/                   # 异常定义 + 全局异常处理
│   ├── filter/                      # 日志过滤器
│   ├── Interceptor/                 # JWT 登录拦截器
│   └── Utils/                       # 工具类（JWT、加密、Redis、短信、邮件）
├── Controller/                      # REST 控制器
├── dto/request/ & response/         # 请求/响应 DTO
├── entity/                          # 数据库实体
├── Mapper/                          # MyBatis-Plus Mapper
└── Service/
    ├── impl/                        # 业务实现
    ├── mq/                          # RabbitMQ 消费者 + 死信队列
    └── activityStatusHandler/       # 活动状态机（责任链模式）
```

## 架构设计

### 抽奖流程

```
Client → Controller → RabbitMQ → MqReceiver → 状态检查 → 状态流转 → 保存中奖记录 → 异步通知（短信+邮件）
                                                                    ↓ 失败
                                                              死信队列 → 重试/回滚
```

### 状态机

活动、奖品、用户三者状态通过责任链模式的 `ActivityStatusManager` 协调流转：
- **奖品状态** / **用户状态**（优先级 1）：INIT → COMPLETED
- **活动状态**（优先级 2）：RUNNING → COMPLETED（所有奖品完成后触发）

状态变更事务化，失败自动回滚。

## 许可证

MIT License
