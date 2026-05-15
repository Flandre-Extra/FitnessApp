# FitnessApp 项目上下文

更新日期：2026-04-22
适用目标：让新的 AI 仅阅读本文件即可快速、完整、精确地理解并继续维护本项目。

---

## 1. 项目总览

项目名称：健身助手（原 FitnessApp）

系统组成：
- Android 客户端：fitnessapp
- Spring Boot 后端：FitnessApp_Backend
- MySQL 数据库：fitness_app
- 管理后台：后端静态页面 + Session 登录
- AI 推荐：后端调用 OpenAI 兼容接口（默认关闭）

业务范围：
- 用户注册登录、个人信息维护
- 运动记录（增删改查）
- 步数记录（按日期聚合，新增语义为有则更新）
- 运动计划与提醒（含重复周期、完成状态）
- 动作库展示
- 管理员后台统计与数据清理
- AI 训练建议生成

---

## 2. 工作区结构（事实）

根目录关键文件：
- fitnessapp.sql：建表脚本（核心表结构）
- fitnessappextra.sql：动作基础数据插入脚本（30 条英文原始数据）
- emptyDatabase.sql：演示清库脚本（保留 sport_action）
- SELECT_ALL.sql：全表查询脚本
- project_context_ai.md：本文件

核心目录：
- fitnessapp：Android 工程
- FitnessApp_Backend：后端工程


---

## 3. 技术栈与关键依赖

Android：
- Java
- Retrofit 2.9.0
- OkHttp 4.12.0
- Gson Converter
- Glide（含 GIF）
- MPAndroidChart
- Markwon（Markdown 渲染）

Backend：
- Spring Boot 2.7.6
- MyBatis（注解式 Mapper）
- MySQL
- JWT（用户鉴权）
- HttpSession（管理员后台）

构建：
- Android：Gradle Wrapper
- Backend：Maven Wrapper

---

## 4. 运行与联调基线

### 4.1 Android
- 构建命令：
  - cd fitnessapp
  - .\gradlew.bat assembleDebug

### 4.2 Backend
- 构建命令：
  - cd FitnessApp_Backend
  - .\mvnw.cmd -DskipTests compile
- 运行命令：
  - .\mvnw.cmd spring-boot:run

### 4.3 后端配置基线
文件：FitnessApp_Backend/src/main/resources/application.properties
- server.port=8080
- 数据库：jdbc:mysql://localhost:3306/fitness_app
- spring.profiles.include=local
- AI 默认关闭：fitness.ai.enabled=false（可由 local 覆盖）

### 4.4 网络地址规则
文件：fitnessapp/app/src/main/java/com/example/fitnessapp/ServerConfig.java
- 当前默认：10.0.2.2:8080（Android 模拟器访问宿主机）
- 模拟器联调：优先使用 10.0.2.2
- 真机联调：改为电脑当前局域网/热点 IP，并重新打包

### 4.5 资源 URL 归一化
ServerConfig.normalizeMediaUrl 会把以下地址替换为 BASE_URL：
- http://localhost:8080/
- http://127.0.0.1:8080/
- http://10.0.2.2:8080/

---

## 5. 品牌、图标、构建产物现状

### 5.1 品牌
- App 名称：健身助手
  - 文件：fitnessapp/app/src/main/res/values/strings.xml
- 管理后台标题：健身助手 管理后台
  - 文件：FitnessApp_Backend/src/main/resources/static/admin/index.html

### 5.2 APK 命名
- 输出名：健身助手.apk
  - 文件：fitnessapp/app/build.gradle
  - 通过 androidComponents.onVariants 设置 outputFileName

### 5.3 启动图标真实来源
文件：fitnessapp/app/src/main/AndroidManifest.xml
- android:icon=@mipmap/ic_launcher
- android:roundIcon=@mipmap/ic_launcher_round

---

## 6. 数据库模型（精确字段）

来源：fitnessapp.sql

### 6.1 user
- user_id int PK AI
- username varchar(50) unique
- password varchar(32)
- current_token varchar(512)
- create_time datetime default current_timestamp

### 6.2 sport_record
- record_id int PK AI
- user_id int
- sport_type varchar(20)
- duration int
- calorie int
- sport_date date
- remark varchar(200) default ''
- create_time datetime default current_timestamp

### 6.3 step_record
- step_id int PK AI
- user_id int
- step_count int default 0
- calorie int default 0
- record_date date
- unique(user_id, record_date)

### 6.4 sport_plan
- plan_id int PK AI
- user_id int
- plan_name varchar(50)
- sport_content varchar(200)
- remind_time time
- repeat_cycle varchar(20) default '每天'
- is_finish tinyint default 0
- create_time datetime default current_timestamp

### 6.5 sport_action
- action_id int PK AI
- action_name varchar(50)
- action_desc text
- action_img varchar(255) default ''

当前数据状态说明：
- sport_action 已被恢复。
- fitnessappextra.sql 含 30 条基础动作插入语句（原始英文）。
- 线上库中已执行中文翻译回写（动作名称与步骤描述为中文）。

---

## 7. 鉴权与会话机制（关键）

### 7.1 用户端鉴权
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/interceptor/LoginInterceptor.java

流程：
1. 读取 Authorization 头
2. 允许 Bearer 前缀
3. 校验 token 存在与过期
4. 解析 userId
5. 校验是否为当前有效 token（单设备）
6. 通过后将 userId 注入 request attribute

401 返回语义：
- 未登录，请先登录
- 登录已过期，请重新登录
- 账号已在其他设备登录，当前设备已下线

### 7.2 拦截白名单
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/config/WebConfig.java

放行路径：
- /api/user/login
- /api/user/register
- /api/user/send-code
- /api/action/list
- /api/action/detail
- /exercise_gifs/**
- 图片静态资源后缀
- /admin/**
- /api/admin/**

### 7.3 单设备登录持久化
文件：
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/service/UserSessionService.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/config/SchemaMigrationRunner.java

规则：
- 登录成功写入 user.current_token
- 每次请求比对 current_token
- 新设备登录覆盖旧 token，旧设备下次请求 401
- 后端重启后仍生效（token 已落库）

---

## 8. 客户端网络与状态规则

文件：fitnessapp/app/src/main/java/com/example/fitnessapp/RetrofitClient.java

关键行为：
- 自动注入 Authorization 头（来自 SPUtils）
- 全局处理 HTTP 401：
  - 解析后端 msg
  - Toast 提示
  - 清除 token
  - 跳转 LoginActivity 并清空任务栈
- 超时策略：connect 30s，write 30s，read 180s（兼容 AI 慢响应）

---

## 9. 后端接口契约（控制器级）

说明：以下均为实际控制器注解路径，不是推测。

### 9.1 用户模块 /api/user
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/UserController.java
- POST /send-code
- POST /register
- POST /login
- GET /info
- POST /update-username
- POST /update-email
- POST /update-password

### 9.2 步数模块 /api/step
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/StepRecordController.java
- GET /list
- POST /add
- POST /add-or-update
- POST /update
- POST /delete

关键规则：
- /add 与 /add-or-update 都进入 addStepRecord 语义（按日期有则更新）。
- update/delete 前会校验记录归属 userId。

### 9.3 运动记录模块 /api/sport（兼容 /api/record）
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/SportRecordController.java
- GET /list
- POST /add
- POST /update
- POST /delete

关键规则：
- update/delete 前会校验记录归属 userId。

### 9.4 计划模块 /api/plan
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/SportPlanController.java
- GET /list
- POST /add
- POST /update
- POST /finish
- POST /delete

关键规则：
- remindTime 按 HH:mm 解析。
- finish/delete 会校验 userId 所有权。

### 9.5 动作模块 /api/action
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/SportActionController.java
- POST /add
- GET /list
- GET /detail
- POST /update
- DELETE /delete

说明：
- list/detail 走公开访问（白名单）。

### 9.6 AI 模块 /api/ai
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/AiWorkoutController.java
- POST /workout-recommend

说明：
- 需要 JWT 登录态。
- 未开启 AI 或未配置密钥时可能返回 503。

### 9.7 管理员模块 /api/admin
文件：FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/AdminController.java
- POST /login
- POST /logout
- GET /me
- GET /overview
- GET /users
- GET /sport-records
- GET /step-records
- GET /plans
- GET /actions
- POST /sport-records/delete
- POST /step-records/delete
- POST /plans/delete
- POST /actions/delete

说明：
- 管理员走 Session，不走 JWT。

---

## 10. Android 端接口映射（ApiService）

文件：fitnessapp/app/src/main/java/com/example/fitnessapp/ApiService.java

已对接接口：
- 用户：send-code、register、login、info、update-username、update-email、update-password
- 动作：api/action/list
- 步数：api/step/list、api/step/add、api/step/update、api/step/delete
- 运动：api/sport/list、api/sport/add、api/sport/update、api/sport/delete
- 计划：api/plan/list、api/plan/add、api/plan/update、api/plan/finish、api/plan/delete
- AI：api/ai/workout-recommend

---

## 11. 演示与运维 SQL 约定

### 11.1 查询全库
文件：SELECT_ALL.sql
- 直接查询 user、step_record、sport_record、sport_plan、sport_action

### 11.2 演示前清库
文件：emptyDatabase.sql
- 只清空：sport_plan、sport_record、step_record、user
- 保留：sport_action

强约束：
- 任何演示清库脚本中都不允许出现 TRUNCATE TABLE sport_action。

---

## 12. 当前已知问题与真实边界

1) 后端独立 Run 配置可能失败
- 现象：使用某些 IDE Java 启动配置时出现 Exit Code 1。
- 建议：优先使用 Maven Wrapper 启动（spring-boot:run）验证服务是否可用。

2) 网络连通性高度依赖地址模式
- 模拟器：10.0.2.2
- 真机：局域网/热点 IP
- 混用同一 APK 跨模式，容易导致联调失败。

3) 管理员接口未走 JWT
- 属于设计选择，不是缺陷。

4) 动作基础数据
- 原始导入脚本是英文，当前库中已翻译为中文。
- 若重建数据库后直接导入 fitnessappextra.sql，会回到英文版本。

---

## 13. 新 AI 接管执行顺序（建议）

1. 先看本文件，再看以下入口：
- fitnessapp/app/src/main/java/com/example/fitnessapp/ServerConfig.java
- fitnessapp/app/src/main/java/com/example/fitnessapp/RetrofitClient.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/interceptor/LoginInterceptor.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/UserController.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/SportRecordController.java

2. 先验证后端可运行，再联调客户端。

3. 涉及数据库重置时，默认使用 emptyDatabase.sql，不自行写 TRUNCATE 全表。

4. 涉及图标问题时，只检查 AndroidManifest + mipmap，不把预览文件当运行资源。

---

## 14. 关键事实来源清单

为避免误判，本文件内容均可在下列文件中直接复核：
- fitnessapp.sql
- fitnessappextra.sql
- emptyDatabase.sql
- SELECT_ALL.sql
- fitnessapp/app/src/main/java/com/example/fitnessapp/ApiService.java
- fitnessapp/app/src/main/java/com/example/fitnessapp/RetrofitClient.java
- fitnessapp/app/src/main/java/com/example/fitnessapp/ServerConfig.java
- fitnessapp/app/src/main/AndroidManifest.xml
- fitnessapp/app/src/main/res/values/strings.xml
- fitnessapp/app/build.gradle
- FitnessApp_Backend/src/main/resources/application.properties
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/config/WebConfig.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/interceptor/LoginInterceptor.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/service/UserSessionService.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/config/SchemaMigrationRunner.java
- FitnessApp_Backend/src/main/java/com/example/fitnessapp_backend/controller/*.java
- FitnessApp_Backend/src/main/resources/static/admin/index.html
