import api from '@/api/axios';

export const approveSettlement = async (id: number) => {
  const response = await api.post(`/api/admin/settlements/${id}/approve`);
  return response.data;
};

export const distributeRegion = async (regionId: number, payload?: object) => {
  const response = await api.post(`/api/admin/regions/${regionId}/distribute`, payload);
  return response.data;
};