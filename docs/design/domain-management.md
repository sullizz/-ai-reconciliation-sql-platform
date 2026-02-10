# 域管理模块设计

## 功能定义
域管理是整个平台的基础，用户通过可视化画布管理业务域及其上下游关系。

## 核心功能

### 1. 画布交互
- **节点操作**：支持节点拖拽、缩放、平移（React Flow内置）
- **连线操作**：拖拽域节点的输出端口到另一个域的输入端口
- **批量操作**：支持框选多个节点进行批量操作
- **层级结构**：域可以作为父容器，内部包含子域

### 2. 域节点操作
| 操作 | 说明 |
|------|------|
| 新增域 | 点击画布空白处/工具栏按钮 |
| 编辑域 | 双击节点打开编辑面板（修改名称、描述） |
| 删除域 | 右键菜单 → 删除（需确认是否有下游依赖） |
| 层级管理 | 支持将域拖入另一个域成为子域 |

### 3. 连线操作
- 连线表示"数据流向"，如：订单域 → 支付域
- 删除连线：选中连线后按Delete或右键删除

## 数据模型

```sql
-- 域表
CREATE TABLE domain (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL COMMENT '域名称',
    description VARCHAR(500) COMMENT '域描述',
    parent_id BIGINT COMMENT '父域ID，NULL表示顶级域',
    position_x INT COMMENT '画布X坐标',
    position_y INT COMMENT '画布Y坐标',
    created_by VARCHAR(50),
    created_time DATETIME,
    updated_time DATETIME,
    INDEX idx_parent_id (parent_id)
) COMMENT '业务域表';

-- 域关系表（连线）
CREATE TABLE domain_relation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_domain_id BIGINT NOT NULL COMMENT '源域ID',
    target_domain_id BIGINT NOT NULL COMMENT '目标域ID',
    created_by VARCHAR(50),
    created_time DATETIME,
    INDEX idx_source (source_domain_id),
    INDEX idx_target (target_domain_id)
) COMMENT '域关系表';
```

## 前端页面结构

```
域管理页面
├── 顶部工具栏
│   ├── 新增域按钮
│   ├── 保存布局按钮
│   └── 缩放控制(+/-/适应)
├── 主画布区域
│   ├── 域节点（可拖拽）
│   │   ├── 域名称
│   │   ├── 表数量徽章
│   │   └── 输入/输出端口
│   └── 连线（箭头）
└── 右侧面板（双击域节点显示）
    ├── 域信息编辑
    └── 表管理入口
```

## 域节点数据结构

```typescript
interface DomainNode {
  id: string;
  type: 'domain';
  position: { x: number; y: number };
  data: {
    name: string;
    description: string;
    tableCount: number;
    parentId?: string;
    children?: string[];  // 子域ID列表
  };
}

interface DomainEdge {
  id: string;
  source: string;  // 源域ID
  target: string;  // 目标域ID
  type: 'dataflow';
}
```

## API接口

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
