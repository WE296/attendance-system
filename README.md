# 企业员工考勤与请假系统

> 基于 Spring Boot 3.4 + Vue 3 + MySQL 8.0 的中小企业考勤管理数字化解决方案

**线上访问**：`http://your-server-ip:8080`（部署后替换为实际地址）

---

## 目录

- [技术栈](#技术栈)
- [功能概览](#功能概览)
- [本地部署](#本地部署)
- [服务器部署（Docker）](#服务器部署docker)
- [项目结构](#项目结构)
- [默认账号](#默认账号)
- [API 文档](#api-文档)

---

## 技术栈

| 层 | 技术 | 版本 |
|---|------|------|
| 后端框架 | Spring Boot | 3.4.6 |
| ORM | MyBatis-Plus | 3.5.8 |
| 数据库 | MySQL | 8.0 |
| 连接池 | HikariCP | 5.1 |
| 安全 | JWT + bcrypt | jjwt 0.12.6 |
| 前端框架 | Vue.js | 3.5 |
| UI 组件 | Element Plus | 2.9 |
| 构建工具 | Vite | 6.4 |
| Java | JDK | 21 |

---

## 功能概览

- 🔐 用户认证（JWT 无状态 + RBAC 四角色）
- 📝 请假/出差申请（额度校验 + 日期冲突检测）
- ✅ 审批流转（通过/驳回 + 批量审批 + 额度扣除）
- 📅 考勤打卡（GPS 定位 + 迟到早退判定）
- 📊 报表统计（月报/周报/出勤率 + Excel 导出）
- ⚙️ 系统管理（用户/部门/角色/请假类型/节假日）
- 🔔 消息通知（审批提醒 + 异常告警）
- 📋 审计日志（关键操作自动记录）
- 📱 响应式布局（支持 PC + 移动端）

---

## 本地部署

### 前置条件

| 软件 | 最低版本 | 说明 |
|------|---------|------|
| JDK | 21 | 后端运行环境 |
| MySQL | 8.0 | 数据库 |
| Node.js | 18+ | 前端构建 |
| Maven | 3.8+ | 后端构建（可选，IDEA 内置） |
| Git | 任意 | 克隆项目（可选） |

### 第一步：启动 MySQL 并创建数据库

```sql
CREATE DATABASE IF NOT EXISTS attendance_system
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
```

### 第二步：导入表结构和种子数据

```bash
mysql -u root -p attendance_system < src/main/resources/schema.sql
```

### 第三步：配置数据库连接

编辑 `src/main/resources/application.yml`，修改数据库用户名和密码：

```yaml
spring:
  datasource:
    username: root
    password: 你的密码
```

### 第四步：启动后端

**方式 A — IDEA 直接运行**

打开 `src/main/java/com/example/attendance/AttendanceApplication.java`，点击 `main` 方法左侧绿色三角 ▶ 运行。

**方式 B — Maven 命令行**

```bash
mvn clean package -DskipTests
java -jar target/attendance-system-1.0.0-SNAPSHOT.jar
```

后端启动成功后访问：`http://localhost:8080/api/doc.html`

### 第五步：启动前端

```bash
cd src/frontend
npm install
npm run dev
```

前端启动后访问：`http://localhost:3000`

> Vite 开发服务器会自动将 `/api` 请求代理到后端 `http://localhost:8080`

---

## 服务器部署（Docker）

### 一键启动

```bash
# 1. 构建后端 JAR
mvn clean package -DskipTests

# 2. 启动所有服务（MySQL + 后端）
docker compose up -d

# 3. 查看日志
docker compose logs -f backend
```

### Docker 架构

```
┌─────────────────────────────────┐
│  docker compose                 │
│  ┌──────────┐  ┌─────────────┐  │
│  │  MySQL   │  │   Backend    │  │
│  │  :3306   │←─│   :8080      │  │
│  │  (内网)   │  │  (外网暴露)   │  │
│  └──────────┘  └─────────────┘  │
└─────────────────────────────────┘
```

### 前端部署（Nginx）

```bash
cd src/frontend
npm run build
# 将 dist/ 目录部署到 Nginx
```

Nginx 配置示例：

```nginx
server {
    listen 80;
    server_name your-domain.com;

    # 前端静态文件
    location / {
        root /var/www/attendance-frontend/dist;
        index index.html;
        try_files $uri $uri/ /index.html;
    }

    # API 代理到后端
    location /api/ {
        proxy_pass http://localhost:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## 项目结构

```
企业员工考勤与请假系统/
├── README.md                    ← 本文件
├── pom.xml                      ← Maven 依赖管理
├── Dockerfile                   ← 后端 Docker 镜像
├── docker-compose.yml           ← 一键部署
├── application.yml              ← 应用配置（已移至 resources）
├── 实验报告.md                   ← 毕业设计实验报告
├── 数据库表结构设计.sql           ← 完整 DDL + 注释
├── 产品需求文档（PRD）.md
├── 产品路线图.md
├── ER图.mmd                     ← ER 图（Mermaid）
├── 用例图_UCD.mmd               ← 用例图（Mermaid）
├── 数据流图_DFD.mmd             ← 数据流图（Mermaid）
├── src/
│   ├── main/
│   │   ├── java/com/example/attendance/
│   │   │   ├── AttendanceApplication.java    ← 启动类
│   │   │   ├── aspect/          ← AOP 切面（审计日志）
│   │   │   ├── common/          ← 公共类（Result/异常/全局处理）
│   │   │   ├── config/          ← 配置（MyBatis-Plus/密码/MVC）
│   │   │   ├── controller/      ← REST 控制器（9 个）
│   │   │   ├── dto/             ← 数据传输对象
│   │   │   ├── entity/          ← 数据库实体（15 张表）
│   │   │   ├── mapper/          ← MyBatis Mapper 接口
│   │   │   ├── security/        ← JWT + 认证拦截器
│   │   │   ├── service/         ← 业务接口 + 实现
│   │   │   └── task/            ← 定时任务
│   │   └── resources/
│   │       └── schema.sql       ← DDL + 种子数据
│   ├── frontend/                ← Vue 3 前端项目
│   │   ├── src/
│   │   │   ├── api/             ← API 封装
│   │   │   ├── components/      ← 组件
│   │   │   ├── router/          ← 路由
│   │   │   ├── utils/           ← 工具
│   │   │   └── views/           ← 页面（15 个）
│   │   └── package.json
│   └── test/                    ← 单元测试（JUnit 5 + Mockito）
└── .claude/skills/              ← Claude 技能（html-ppt）
```

---

## 默认账号

| 用户名 | 密码 | 角色 | 说明 |
|--------|------|------|------|
| `admin` | `admin123` | 系统管理员 | 全部权限 |
| `zhangsan` | `admin123` | 普通员工 | EMP002 |
| `lisi` | `admin123` | 普通员工 | EMP003 |
| `manager1` | `admin123` | 部门经理 | MGR001 |
| `hr_li` | `admin123` | HR专员 | HR001 |

> 所有测试用户密码均为 `admin123`。也支持用工号登录。

---

## API 文档

后端启动后访问 Swagger 文档：

```
http://localhost:8080/api/doc.html
```

### 主要接口一览

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/login` | 用户登录 |
| GET | `/api/leaves` | 请假列表 |
| POST | `/api/leaves` | 提交请假 |
| GET | `/api/leaves/balance` | 请假额度 |
| GET | `/api/leaves/pending` | 待审批（请假） |
| POST | `/api/trips` | 提交出差 |
| GET | `/api/trips/pending` | 待审批（出差） |
| POST | `/api/approvals` | 审批操作 |
| POST | `/api/attendances/clock` | 手动打卡 |
| GET | `/api/attendances/calendar` | 考勤日历 |
| GET | `/api/attendances/summary` | 月度汇总 |
| GET | `/api/attendances/weekly` | 本周摘要 |
| GET | `/api/attendances/team/today` | 团队今日 |
| GET | `/api/admin/users` | 用户列表 |
| GET | `/api/admin/reports` | 公司报表 |
| GET | `/api/admin/export/attendance` | 导出考勤 Excel |
| GET | `/api/notifications` | 消息通知 |
| GET | `/api/approvals/history` | 审批记录 |
| POST | `/api/remedies` | 补卡申请 |

---

## 许可证

MIT License — 仅用于学习和毕业设计。
