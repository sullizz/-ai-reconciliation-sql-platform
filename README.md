# AI辅助Hive表核对SQL生成平台

## 项目简介

这是一个面向业务开发人员的AI辅助Hive表核对SQL生成平台。通过可视化配置+AI理解的方式，将繁琐的数据核对SQL编写工作自动化。

## 核心功能

### 1. 域管理
- 可视化画布管理业务域及其上下游关系
- 支持节点拖拽、缩放、平移
- 支持域的层级结构
- 通过箭头连线表示数据流向

### 2. 表管理
- 通过粘贴Hive DDL语句自动解析表结构
- 自动提取表名、字段、类型、注释等信息
- 支持分区字段识别

### 3. 核对配置
- 左右分屏展示两个表的字段列表
- 拖拽连线配置字段核对关系
- AI智能推荐字段映射
- 分级配置（基础配置+高级配置）

### 4. AI生成SQL
- 支持GLM/DeepSeek模型
- 快速生成初版SQL
- 可选继续对话优化
- 支持多种核对类型（数值相等、数值范围、记录数、完整性）

### 5. SQL管理
- 列表展示已保存的核对SQL
- 查看详情（包含配置、字段映射、SQL）

## 技术栈

### 后端
| 层级 | 技术选型 |
|------|----------|
| 框架 | Spring Boot 2.7.18 |
| 持久层 | MyBatis-Plus 3.5.5 |
| 数据库 | MySQL |
| AI模型 | GLM / DeepSeek |
| 工具类 | Hutool |

### 前端
| 层级 | 技术选型 |
|------|----------|
| 框架 | React 18 + TypeScript |
| 路由 | React Router v6 |
| 状态管理 | Zustand |
| UI组件 | Ant Design 5 |
| 可视化 | React Flow |
| 构建工具 | Vite |

## 快速开始

### 后端启动

#### 1. 环境要求
- JDK 1.8+
- Maven 3.6+
- MySQL 5.7+

#### 2. 数据库初始化
```bash
mysql -u root -p < src/main/resources/sql/init.sql
```

#### 3. 配置文件修改
修改 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/reconciliation_platform
    username: root
    password: your_password

ai:
  provider: glm  # glm 或 deepseek
  api-key: your_api_key
  model: glm-4
```

#### 4. 启动后端
```bash
mvn clean install
mvn spring-boot:run
```

后端API访问地址：`http://localhost:8080/api`

### 前端启动

#### 1. 安装依赖
```bash
cd web
npm install
```

#### 2. 启动开发服务器
```bash
npm run dev
```

前端访问地址：`http://localhost:3000`

#### 3. 构建生产版本
```bash
npm run build
```

## API文档

### 域管理
```
POST   /api/domains              创建域
GET    /api/domains              获取域列表
GET    /api/domains/{id}         获取域详情
PUT    /api/domains/{id}         更新域
DELETE /api/domains/{id}         删除域
POST   /api/domains/relations    创建域关系
DELETE /api/domains/relations/{id}  删除域关系
GET    /api/domains/tree         获取域树结构
PUT    /api/domains/layout       保存画布布局
```

### 表管理
```
POST   /api/tables                创建表
GET    /api/tables/by-domain/{domainId}   获取域下的表列表
GET    /api/tables/{id}           获取表详情
PUT    /api/tables/{id}           更新表
DELETE /api/tables/{id}           删除表
POST   /api/tables/parse-ddl      解析DDL语句
GET    /api/tables/{id}/columns   获取表字段列表
```

### 核对配置
```
POST   /api/reconciliation/configs           创建核对配置
GET    /api/reconciliation/configs           获取配置列表
GET    /api/reconciliation/configs/{id}      获取配置详情
PUT    /api/reconciliation/configs/{id}      更新配置
DELETE /api/reconciliation/configs/{id}      删除配置
POST   /api/reconciliation/configs/field-mapping  AI推荐字段映射
POST   /api/reconciliation/configs/validate       验证配置
```

### AI生成SQL
```
POST   /api/ai/generate-sql          生成SQL（首次）
POST   /api/ai/continue-chat         继续对话优化
```

### SQL管理
```
POST   /api/reconciliation/sqls        保存SQL
GET    /api/reconciliation/sqls        获取SQL列表
GET    /api/reconciliation/sqls/{id}   获取SQL详情
POST   /api/reconciliation/sqls/{id}/copy  复制SQL
DELETE /api/reconciliation/sqls/{id}   删除SQL
```

## 项目结构

```
ai-reconciliation-sql-platform/
├── docs/                    # 设计文档
│   ├── design/             # 详细设计
│   └── api/                # API设计
├── src/main/
│   ├── java/com/jd/reconciliation/
│   │   ├── common/         # 通用类
│   │   ├── config/         # 配置类
│   │   ├── controller/     # 控制器
│   │   ├── dto/            # 数据传输对象
│   │   ├── entity/         # 实体类
│   │   ├── mapper/         # MyBatis Mapper
│   │   └── service/        # 服务层
│   └── resources/
│       ├── mapper/         # MyBatis XML
│       ├── sql/            # SQL脚本
│       └── application.yml # 配置文件
├── web/                    # 前端项目
│   ├── src/
│   │   ├── components/     # React组件
│   │   ├── pages/          # 页面
│   │   ├── services/       # API服务
│   │   ├── types/          # TypeScript类型
│   │   ├── utils/          # 工具函数
│   │   ├── App.tsx         # 主应用
│   │   └── main.tsx        # 入口
│   ├── package.json
│   └── vite.config.ts
└── pom.xml                 # Maven配置
```

## 开发规范

本项目基于 [JDOxyGent4j](https://github.com/jd-opensource/JDOxyGent4J) 框架的开发规范。

## License

Copyright © JD Open Source
