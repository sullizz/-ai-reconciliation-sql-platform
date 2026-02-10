# 数据库配置指南

## 步骤1: 创建数据库

请手动执行以下命令（需要MySQL root密码）：

```bash
# 登录MySQL
mysql -u root -p

# 创建数据库
CREATE DATABASE IF NOT EXISTS reconciliation_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# 退出
exit;
```

## 步骤2: 初始化表结构

```bash
cd /Users/zhanghao.1095/IdeaProjects/ai-reconciliation-sql-platform
mysql -u root -p reconciliation_platform < src/main/resources/sql/init.sql
```

## 步骤3: 配置数据库密码

编辑 `src/main/resources/application.yml`，设置你的MySQL密码：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/reconciliation_platform
    username: root
    password: 你的MySQL密码
```

## 步骤4: 启动后端

```bash
export JAVA_HOME=/Users/zhanghao.1095/Library/Java/JavaVirtualMachines/ms-17.0.15/Contents/Home
mvn spring-boot:run
```

完成后请告诉我，我将继续后续的模块实现。
