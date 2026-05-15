# 健身助手 (FitnessApp)

全栈健身管理应用——Android 客户端 + Spring Boot 后端 + MySQL。

## 功能

| 模块 | 说明 |
|------|------|
| 用户系统 | 邮箱注册/登录，JWT 鉴权，单设备登录 |
| 运动记录 | 增删改查 + MPAndroidChart 卡路里柱状图 |
| 步数统计 | 手机传感器实时计步 + 手动录入，前台服务 24h 运行 |
| 运动计划 | 周期性提醒（AlarmManager），支持每天/每周/每月/自定义N天 |
| 动作库 | 30 个健身动作 GIF 演示 + 分步说明 |
| AI 训练建议 | OpenAI 兼容接口，默认对接 DeepSeek，生成个性化训练方案 |
| 管理后台 | 纯 HTML Dashboard，全站数据统计 + CRUD |

## 技术栈

**Android 客户端**
- Java 11 / Gradle 9.3.1 / AGP 9.1.0 / minSdk 24 / targetSdk 36
- Retrofit 2.9 + OkHttp 4.12 + Gson
- Glide 4.16 (GIF 支持) / MPAndroidChart / Markwon (Markdown 渲染)
- Material 3 + BottomNavigationView

**后端**
- Spring Boot 2.7.6 + MyBatis 2.3.0 (注解式 Mapper)
- MySQL 8 + JWT (jjwt 0.11.5) / HttpSession
- QQ SMTP 邮件验证码 / DeepSeek AI 集成

## 快速开始

### 1. 数据库

```sql
CREATE DATABASE fitness_app DEFAULT CHARSET utf8mb4;
SOURCE fitnessapp.sql;
SOURCE fitnessappextra.sql;
```

### 2. 后端

```bash
cd FitnessApp_Backend

# 配置环境变量（或改 application.properties）
# FITNESS_DB_PASSWORD / FITNESS_MAIL_USERNAME / FITNESS_MAIL_PASSWORD / FITNESS_AI_API_KEY

./mvnw spring-boot:run
# 访问 http://localhost:8080
# 管理后台 http://localhost:8080/admin/index.html (admin / 默认密码见配置)
```

### 3. Android

```bash
cd fitnessapp

# 创建 local.properties（已 gitignore）
echo "sdk.dir=你的Android SDK路径" > local.properties
echo "jdk.dir=你的JDK路径" >> local.properties

./gradlew assembleDebug
# APK 输出在 app/build/outputs/apk/debug/健身助手.apk
```

模拟器联调默认连接 `10.0.2.2:8080`，真机需修改 `ServerConfig.java` 为局域网 IP。

## 项目结构

```
FitnessApp/
├── fitnessapp/              # Android 客户端
│   ├── app/src/main/
│   │   ├── java/.../        # 37 个 Java 源文件
│   │   └── res/             # 布局/资源/图标
│   └── gradle/
├── FitnessApp_Backend/      # Spring Boot 后端
│   └── src/main/
│       ├── java/.../        # 34 个 Java 源文件
│       └── resources/
│           └── static/
│               ├── admin/   # 管理后台
│               └── exercise_gifs/  # 30 个动作演示 GIF
├── fitnessapp.sql           # 建表脚本 (5 张表)
├── fitnessappextra.sql      # 动作基础数据 (30 条)
├── emptyDatabase.sql        # 演示清库脚本
└── SELECT_ALL.sql           # 全表查询
```

## API 端点 (42 个)

详见 [project_context_ai.md](./project_context_ai.md) 完整接口文档。

## License

MIT
