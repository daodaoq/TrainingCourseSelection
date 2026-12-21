import { api, post, put, query } from '../../shared/api'
import type { CampaignView, Coupon } from './types'
export const marketingApi = {
  campaigns: () => api<CampaignView[]>('/marketing/campaigns'),
  coupons: () => api<Coupon[]>('/marketing/coupons'),
  eligible: (courseId: number) =>
    api<Coupon[]>('/marketing/coupons/eligible' + query({ courseId })),
  claim: (id: number) => post<Coupon>('/marketing/campaigns/' + id + '/claim'),
  adminCampaigns: () => api<CampaignView[]>('/admin/marketing/campaigns'),
  save: (id: number | undefined, form: unknown) =>
    id
      ? put<CampaignView>('/admin/marketing/campaigns/' + id, form)
      : post<CampaignView>('/admin/marketing/campaigns', form),
  change: (id: number, active: boolean) =>
    post<CampaignView>('/admin/marketing/campaigns/' + id + '/' + (active ? 'activate' : 'pause')),
}
