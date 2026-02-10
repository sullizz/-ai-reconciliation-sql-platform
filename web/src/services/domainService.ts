import { http } from './api';
import type {
  Domain,
  DomainRelation,
  LayoutSaveRequest,
} from '@/types';

// 域管理API
export const domainApi = {
  // 获取域列表
  list: () => {
    return http.get<Domain[]>('/domains');
  },

  // 获取域树结构
  getTree: () => {
    return http.get<Domain[]>('/domains/tree');
  },

  // 获取域详情
  getById: (id: number) => {
    return http.get<Domain>(`/domains/${id}`);
  },

  // 创建域
  create: (data: Omit<Domain, 'id' | 'createdTime' | 'updatedTime'>) => {
    return http.post<number>('/domains', data);
  },

  // 更新域
  update: (id: number, data: Omit<Domain, 'id' | 'createdTime' | 'updatedTime'>) => {
    return http.put<void>(`/domains/${id}`, data);
  },

  // 删除域
  delete: (id: number) => {
    return http.delete<void>(`/domains/${id}`);
  },

  // 创建域关系
  createRelation: (data: DomainRelation) => {
    return http.post<number>('/domains/relations', data);
  },

  // 获取所有域关系
  getRelations: () => {
    return http.get<DomainRelation[]>('/domains/relations');
  },

  // 删除域关系
  deleteRelation: (id: number) => {
    return http.delete<void>(`/domains/relations/${id}`);
  },

  // 保存画布布局
  saveLayout: (data: LayoutSaveRequest) => {
    return http.put<void>('/domains/layout', data);
  },
};
