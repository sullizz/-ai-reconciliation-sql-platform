# MySQL数据库配置说明

## 配置信息

- **数据库类型**: MySQL 8.x
- **主机**: localhost
- **端口**: 3306
- **数据库名**: reconciliation_platform
- **用户名**: root
- **密码**: 123456
- **字符集**: utf8mb4

## 数据表结构

系统已创建以下8张表：

| 表名 | 说明 |
|------|------|
| `domain` | 业务域表 |
| `domain_relation` | 域关系表 |
| `table_info` | 表信息表 |
| `column_info` | 字段信息表 |
| `reconciliation_config` | 核对配置表 |
| `reconciliation_table` | 核对涉及的表 |
| `reconciliation_field_mapping` | 核对字段映射 |
| `reconciliation_sql` | 生成的核对SQL |

## 验证配置

### 1. 连接MySQL
```bash
mysql -uroot -p123456 -e "USE reconciliation_platform; SHOW TABLES;"
```

### 2. 查看数据
```bash
mysql -uroot -p123456 -e "SELECT * FROM reconciliation_platform.domain;"
```

### 3. 测试API
```bash
# 获取域列表
curl http://localhost:8080/api/domains

# 创建域
curl -X POST http://localhost:8080/api/domains \
  -H "Content-Type: application/json" \
  -d '{"name":"测试域","description":"测试描述"}'
```

## 数据持久化

✅ 数据已从H2内存数据库迁移到MySQL
✅ 数据重启后不会丢失
✅ 支持完整的CRUD操作

## 配置文件

数据库配置位于：
```
src/main/resources/application.yml
```

关键配置：
```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/reconciliation_platform?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: 123456
  jpa:
    hibernate:
      ddl-auto: update  # 自动更新表结构，不会删除数据
```

## 初始化脚本

数据库初始化脚本位于：
```
src/main/resources/sql/mysql-init.sql
```

如需重新初始化：
```bash
mysql -uroot -p123456 < src/main/resources/sql/mysql-init.sql
```

## 系统状态

- ✅ 后端运行在 http://localhost:8080/api
- ✅ 前端运行在 http://localhost:3000
- ✅ MySQL数据库连接正常
- ✅ 数据持久化成功

## 注意事项

⚠️ **重要提示**:
1. 生产环境请修改默认密码
2. 建议定期备份数据库
3. `ddl-auto: update` 会自动更新表结构，但不会删除数据
4. 如需重置数据库，请手动删除表或数据库后重新运行初始化脚本
