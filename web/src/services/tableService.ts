import { http } from './api';
import type {
  TableInfo,
  ColumnInfo,
  DDLParseResponse,
} from '@/types';

// 表管理API
export const tableApi = {
  // 获取域下的表列表
  listByDomain: (domainId: number) => {
    return http.get<TableInfo[]>(`/tables/by-domain/${domainId}`);
  },

  // 获取表详情
  getById: (id: number) => {
    return http.get<TableInfo>(`/tables/${id}`);
  },

  // 创建表
  create: (data: Omit<TableInfo, 'id' | 'createdTime' | 'updatedTime'>) => {
    return http.post<number>('/tables', data);
  },

  // 更新表
  update: (id: number, data: Omit<TableInfo, 'id' | 'createdTime' | 'updatedTime'>) => {
    return http.put<void>(`/tables/${id}`, data);
  },

  // 删除表
  delete: (id: number) => {
    return http.delete<void>(`/tables/${id}`);
  },

  // 解析DDL
  parseDDL: (ddlText: string) => {
    return http.post<DDLParseResponse>('/tables/parse-ddl', { ddlText });
  },

  // 获取表字段列表
  getColumns: (tableId: number) => {
    return http.get<ColumnInfo[]>(`/tables/${tableId}/columns`);
  },
};
