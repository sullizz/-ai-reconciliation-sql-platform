// 类型定义

// 通用响应
export interface ApiResponse<T = any> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

// 域相关
export interface Domain {
  id?: number;
  name: string;
  description?: string;
  parentId?: number;
  positionX: number;
  positionY: number;
  createdBy?: string;
  createdTime?: string;
  updatedTime?: string;
  tableCount?: number;
  children?: Domain[];
}

export interface DomainRelation {
  id?: number;
  sourceDomainId: number;
  targetDomainId: number;
  sourceHandle?: DomainHandleDirection;
  targetHandle?: DomainHandleDirection;
  relationDirection?: DomainRelationDirection;
  createdBy?: string;
  createdTime?: string;
}

export const DOMAIN_HANDLE_DIRECTIONS = ['top', 'right', 'bottom', 'left'] as const;

export type DomainHandleDirection = (typeof DOMAIN_HANDLE_DIRECTIONS)[number];

export const DOMAIN_HANDLE_IDS: Record<DomainHandleDirection, string> = {
  top: 'top',
  right: 'right',
  bottom: 'bottom',
  left: 'left',
};

export const DEFAULT_SOURCE_HANDLE_DIRECTION: DomainHandleDirection = 'right';
export const DEFAULT_TARGET_HANDLE_DIRECTION: DomainHandleDirection = 'left';

export const DOMAIN_RELATION_DIRECTIONS = ['forward', 'reverse', 'bidirectional'] as const;

export type DomainRelationDirection = (typeof DOMAIN_RELATION_DIRECTIONS)[number];

export interface DomainHandleSelection {
  nodeId: string;
  direction: DomainHandleDirection;
}

export interface DomainNodeData {
  label: string;
  domain: Domain;
  onDelete?: (id: number) => void;
  onHandleClick?: (selection: DomainHandleSelection) => void;
  activeSourceHandle?: DomainHandleDirection;
  activeTargetHandle?: DomainHandleDirection;
  connectingSourceNodeId?: string;
  connectingSourceHandle?: DomainHandleDirection;
  isConnectableTarget?: boolean;
}

export interface DomainEdgeData {
  relationDirection: DomainRelationDirection;
  relationIds: number[];
}

export interface LayoutSaveRequest {
  nodes: Array<{
    id: string;
    positionX: number;
    positionY: number;
  }>;
  edges: Array<{
    id: string;
    source: string;
    target: string;
  }>;
}

// 表相关
export interface TableInfo {
  id?: number;
  domainId: number;
  tableName: string;
  tableComment?: string;
  ddlText: string;
  databaseName?: string;
  createdBy?: string;
  createdTime?: string;
  updatedTime?: string;
  columns?: ColumnInfo[];
  partitions?: string[];
}

export interface ColumnInfo {
  id?: number;
  tableId?: number;
  columnName: string;
  columnType: string;
  columnComment?: string;
  isPartition: boolean;
  isPrimary: boolean;
  isRequired: boolean;
  sortOrder: number;
}

export interface DDLParseResponse {
  tableName: string;
  tableComment: string;
  columns: ColumnParseResult[];
  partitions: string[];
}

export interface ColumnParseResult {
  columnName: string;
  columnType: string;
  columnComment?: string;
  isPrimary: boolean;
}

// 核对配置相关
export interface ReconciliationConfig {
  id?: number;
  name: string;
  description?: string;
  checkType: string;
  checkMode: string;
  timeField?: string;
  groupByFields?: string;
  tolerance?: number;
  filterConditions?: string;
  partitionFilter?: string;
  joinType: string;
  createdBy?: string;
  createdTime?: string;
  updatedTime?: string;
}

export interface ReconciliationTable {
  id?: number;
  configId?: number;
  tableId: number;
  tableRole: 'SOURCE' | 'TARGET';
  tableAlias: string;
  sortOrder: number;
  tableName?: string;
  tableComment?: string;
}

export interface FieldMapping {
  id?: number;
  configId?: number;
  sourceTableId?: number;
  sourceFieldId: number;
  targetTableId?: number;
  targetFieldId: number;
  mappingType: 'KEY' | 'VALUE' | 'TIME' | 'DIMENSION';
  sortOrder: number;
  sourceFieldName?: string;
  targetFieldName?: string;
}

export interface FieldMappingRecommendation {
  sourceField: FieldInfo;
  targetField: FieldInfo;
  confidence: number;
  reason: string;
  recommendationSource?: 'LLM' | 'RULE_FALLBACK';
}

export interface FieldInfo {
  id: number;
  name: string;
  type: string;
  comment?: string;
}

// AI生成SQL相关
export interface GenerateSqlRequest {
  configId?: number;
  userDescription: string;
}

export interface GenerateSqlResponse {
  conversationId: string;
  sql: string;
  isComplete: boolean;
  hasQuestion: boolean;
  question?: string;
  suggestions: string[];
  assistantMessage?: string;
  sqlUpdated?: boolean;
}

export interface ContinueChatRequest {
  conversationId: string;
  userMessage: string;
}

// SQL管理相关
export interface ReconciliationSql {
  id?: number;
  configId: number;
  sqlContent: string;
  sqlVersion: number;
  generatedBy?: string;
  generatedTime?: string;
}

export interface SqlListItem {
  id: number;
  name: string;
  description: string;
  checkType: string;
  checkMode: string;
  sourceTables: string[];
  targetTables: string[];
  sqlVersion: number;
  generatedBy: string;
  generatedTime: string;
}

// React Flow 相关
export interface FlowNode {
  id: string;
  type: string;
  position: { x: number; y: number };
  data: {
    label: string;
    domain?: Domain;
  };
}

export interface FlowEdge {
  id: string;
  source: string;
  target: string;
  type?: string;
}
