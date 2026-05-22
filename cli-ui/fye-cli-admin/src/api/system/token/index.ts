import request from '@/config/axios'

// 获取地图签名
const getMapUrl = async () => {
  return await request.get({ url: '/system/token/map' })
}

// 获取地址提示
export const getAddressByKey = (params: any) => {
  return request.get({
    url: 'system/token/inputtips',
    params
  })
}
