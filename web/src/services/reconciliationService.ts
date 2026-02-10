import { http } from './api';
import type {
  ReconciliationConfig,
  GenerateSqlResponse,
  FieldMappingRecommendation,
  SqlListItem,
} from '@/types';

const AI_REQUEST_TIMEOUT_MS = 180000;

// 核对配置API
export const configApi = {
  // 获取配置列表
  list: (params: { page: number; size: number; keyword?: string }) => {
    return http.get<{ records: ReconciliationConfig[]; total: number }>('/reconciliation/configs', {
      params,
    });
  },

  // 获取配置详情
  getById: (id: number) => {
    return http.get<any>(`/reconciliation/configs/${id}`);
  },

  // 创建配置
  create: (data: any) => {
    return http.post<number>('/reconciliation/configs', data);
  },

  // 更新配置
  update: (id: number, data: any) => {
    return http.put<void>(`/reconciliation/configs/${id}`, data);
  },

  // 删除配置
  delete: (id: number) => {
    return http.delete<void>(`/reconciliation/configs/${id}`);
  },

  // AI推荐字段映射
  recommendFieldMapping: (sourceTableId: number, targetTableId: number) => {
    return http.post<FieldMappingRecommendation[]>('/reconciliation/configs/field-mapping', {
      sourceTableId,
      targetTableId,
    });
  },

  // 验证配置
  validate: (data: any) => {
    return http.post<{ valid: boolean; errors: string[]; warnings: string[] }>(
      '/reconciliation/configs/validate',
      data
    );
  },
};

// AI生成SQL API
export const aiApi = {
  // 生成SQL
  generateSql: (data: { configId?: number; userDescription: string }) => {
    return http.post<GenerateSqlResponse>('/ai/generate-sql', data, {
      timeout: AI_REQUEST_TIMEOUT_MS,
    });
  },

  // 继续对话
  continueChat: (data: { conversationId: string; userMessage: string }) => {
    return http.post<GenerateSqlResponse>('/ai/continue-chat', data, {
      timeout: AI_REQUEST_TIMEOUT_MS,
    });
  },
};

// SQL管理API
export const sqlApi = {
  // 获取SQL列表
  list: (params: { page: number; size: number; keyword?: string }) => {
    return http.get<{ records: SqlListItem[]; total: number }>('/reconciliation/sqls', { params });
  },

  // 获取SQL详情
  getById: (id: number) => {
    return http.get<any>(`/reconciliation/sqls/${id}`);
  },

  // 保存SQL
  save: (data: { configId?: number; name?: string; description?: string; sqlContent: string }) => {
    return http.post<number>('/reconciliation/sqls', data);
  },

  // 复制SQL
  copy: (id: number, name: string) => {
    return http.post<number>(`/reconciliation/sqls/${id}/copy`, { name });
  },

  // 删除SQL
  delete: (id: number) => {
    return http.delete<void>(`/reconciliation/sqls/${id}`);
  },
};
