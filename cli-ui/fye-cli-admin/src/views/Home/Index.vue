<template>
  <div>
    <el-card shadow="never">
      <el-skeleton :loading="loading" animated>
        <el-row :gutter="16" justify="space-between">
          <el-col :xl="12" :lg="12" :md="12" :sm="24" :xs="24">
            <div class="flex items-center">
              <el-avatar :src="avatar" :size="70" class="mr-16px">
                <img src="@/assets/imgs/avatar.gif" alt="" />
              </el-avatar>
              <div>
                <div class="text-20px">
                  {{ t('workplace.welcome') }} {{ username }} {{ t('workplace.happyDay') }}
                </div>
                <div class="mt-10px text-14px text-gray-500">
                  {{ t('欢迎您的访问 !') }}
                </div>
              </div>
            </div>
          </el-col>
          <!-- <el-col :xl="12" :lg="12" :md="12" :sm="24" :xs="24">
            <div class="h-70px flex items-center justify-end lt-sm:mt-10px">
              <div class="px-8px text-right">
                <div class="mb-16px text-14px text-gray-400">{{ t('workplace.project') }}</div>
                <CountTo
                  class="text-20px"
                  :start-val="0"
                  :end-val="totalSate.project"
                  :duration="2600" />
              </div>
              <el-divider direction="vertical" />
              <div class="px-8px text-right">
                <div class="mb-16px text-14px text-gray-400">{{ t('workplace.toDo') }}</div>
                <CountTo
                  class="text-20px"
                  :start-val="0"
                  :end-val="totalSate.todo"
                  :duration="2600" />
              </div>
              <el-divider direction="vertical" border-style="dashed" />
              <div class="px-8px text-right">
                <div class="mb-16px text-14px text-gray-400">{{ t('workplace.access') }}</div>
                <CountTo
                  class="text-20px"
                  :start-val="0"
                  :end-val="totalSate.access"
                  :duration="2600" />
              </div>
            </div>
          </el-col> -->
        </el-row>
      </el-skeleton>
    </el-card>
  </div>

  <el-row class="mt-8px m-h-[70vh]" :gutter="8">
    <el-col :xl="15" :lg="15" :md="24" :sm="24" :xs="24" class="mb-8px h-[70vh]">
      <CesiumMap />
    </el-col>
    <el-col :xl="9" :lg="9" :md="24" :sm="24" :xs="24" class="mb-8px h-[70vh]">
      <el-card shadow="never" class="h-[17vh]">
        <template #header>
          <div class="h-3 flex justify-between">
            <span>{{ t('workplace.shortcutOperation') }}</span>
          </div>
        </template>
        <el-skeleton :loading="loading" animated>
          <el-row class="flex short-cut">
            <div v-for="item in shortcut" :key="`team-${item.name}`" class="mb-8px basis-[33.3%]">
              <div class="flex items-center">
                <Icon :icon="item.icon" class="" :style="{ color: item.color }" />
                <el-link
                  class="ml-10px"
                  type="default"
                  :underline="false"
                  @click="handleShortcutClick(item.url)">
                  {{ item.name }}
                </el-link>
              </div>
            </div>
          </el-row>
        </el-skeleton>
      </el-card>
      <el-card shadow="never" class="mt-8px h-[53vh]">
        <template #header>
          <div class="h-3 flex justify-between">
            <span>{{ t('workplace.notice') }}</span>
            <el-link type="primary" :underline="false">{{ t('action.more') }}</el-link>
          </div>
        </template>
        <el-scrollbar max-height="400px">
          <el-skeleton :loading="loading" animated>
            <div v-for="(item, index) in notice" :key="`dynamics-${index}`">
              <div class="flex items-center">
                <el-avatar :src="avatar" :size="35" class="mr-16px">
                  <img src="@/assets/imgs/avatar.gif" alt="" />
                </el-avatar>
                <div>
                  <div class="text-14px">
                    <Highlight :keys="item.keys.map((v) => t(v))">
                      {{ item.type }} : {{ item.title }}
                    </Highlight>
                  </div>
                  <div class="mt-16px text-12px text-gray-400">
                    {{ formatTime(item.date, 'yyyy-MM-dd') }}
                  </div>
                </div>
              </div>
              <el-divider />
            </div>
          </el-skeleton>
        </el-scrollbar>
      </el-card>
    </el-col>
  </el-row>
</template>
<script lang="ts" setup>
import { formatTime } from '@/utils'

import { useUserStore } from '@/store/modules/user'
// import { useWatermark } from '@/hooks/web/useWatermark'
import type { WorkplaceTotal, Notice, Shortcut } from './types'
import { useRouter } from 'vue-router'
import { WarehouseApi, WarehouseVO } from '@/api/erp/stock/warehouse'
import { map, mapDestroy } from '@/components/Earth/src/mapInit'
import { Entity, Cartesian3, VerticalOrigin, ScreenSpaceEventType } from 'cesium'
import InfoWindow from '@/components/Earth/src/components/infoWindow'

defineOptions({ name: 'Index' })

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()
// const { setWatermark } = useWatermark()
const loading = ref(true)
const avatar = userStore.getUser.avatar
const username = userStore.getUser.nickname
// 获取统计数
let totalSate = reactive<WorkplaceTotal>({
  project: 0,
  access: 0,
  todo: 0
})

const getCount = async () => {
  const data = {
    project: 40,
    access: 2340,
    todo: 10
  }
  totalSate = Object.assign(totalSate, data)
}

var warehouseList = [] // 仓库列表

// 获取在地图上展示的仓库列表
const getWarehouseList = async () => {
  warehouseList = await WarehouseApi.getWarehouseOnMapList()
  if (warehouseList.length > 0) {
    renderingWarehouseOnMap(warehouseList)
  }
}

const renderingWarehouseOnMap = (warehouses) => {
  if (map.value == null) return
  warehouses.map((item) => {
    if (map.value == null) return
    map.value.entities.add({
      id: item.id,
      position: Cartesian3.fromDegrees(item.latitude, item.longitude), //经纬度位置转化
      billboard: {
        image: '/map-mark.svg', //图片路径
        verticalOrigin: VerticalOrigin.BOTTOM,
        width: 30,
        height: 30
      },
      properties: { info: item }
    })
  })
  addWarehouseClickEvent()
}

const addWarehouseClickEvent = () => {
  if (map.value == null) return
  map.value.screenSpaceEventHandler.setInputAction(function onLeftClick(movement) {
    if (map.value == null) return
    // 获取点击的位置
    let pickedObject = map.value.scene.pick(movement.position)
    if (pickedObject?.id instanceof Entity) {
      displayWarehouseInfoWindow(pickedObject.id.properties.info.getValue())
    }
  }, ScreenSpaceEventType.LEFT_CLICK)
}

const displayWarehouseInfoWindow = (info: WarehouseVO) => {
  if (map.value == null) return
  // 初始位置位置:经度，维度，高度
  const destination = Cartesian3.fromDegrees(info.latitude, info.longitude, 500)

  // 相机的视角
  const orientation = {
    heading: 6.283185307179581, // 航向角（0=正北）
    pitch: -1.5692848102717099, // 俯仰角（-90=垂直向下，-60=斜视）
    roll: 0
  }
  setTimeout(() => {
    if (map.value) {
      map.value.camera.flyTo({
        duration: 2, // 飞行持续时间（秒）
        destination,
        orientation,
        complete: () => {
          if (!map.value) return
          new InfoWindow(map.value, info)
        }
      })
    }
  }, 1500)
}

// 获取通知公告
let notice = reactive<Notice[]>([])
const getNotice = async () => {
  const data = [
    {
      title: '创建了用户【王采购】',
      type: '日志',
      keys: ['创建用户', 'SYSTEM 用户'],
      date: new Date('2026-03-17 22:25:13')
    },
    {
      title: '更新了角色【销售总监】：【备注】从【销售模块管理员】修改为【】',
      type: '日志',
      keys: ['更新角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:43:07')
    },
    {
      title: '创建了角色【产品总监】',
      type: '日志',
      keys: ['创建角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:42:59')
    },
    {
      title: '创建了角色【仓储总监】',
      type: '日志',
      keys: ['创建角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:41:56')
    },
    {
      title: '更新了角色【实习生】：【显示顺序】从【0】修改为【100】',
      type: '日志',
      keys: ['更新角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:41:19')
    },
    {
      title: '更新了角色【实习生】：【显示顺序】从【1】修改为【0】',
      type: '日志',
      keys: ['更新角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:41:12')
    },
    {
      title: '创建了角色【财务总监】',
      type: '日志',
      keys: ['创建角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:41:01')
    },
    {
      title: '更新了角色【销售总监】：【角色标志】从【seal_manager】修改为【sales_director】',
      type: '日志',
      keys: ['更新角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:40:31')
    },
    {
      title: '更新了角色【销售总监】：【角色标志】从【sealmanager】修改为【seal_manager】',
      type: '日志',
      keys: ['更新角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:17:44')
    },
    {
      title: '更新了角色【实习生】：【备注】从【查看】修改为【查看业务】',
      type: '日志',
      keys: ['更新角色', 'SYSTEM 角色'],
      date: new Date('2026-03-17 21:17:28')
    }
  ]
  notice = Object.assign(notice, data)
}

// 获取快捷入口
let shortcut = reactive<Shortcut[]>([])

const getShortcut = async () => {
  const data = [
    {
      name: '首页',
      icon: 'ion:home-outline',
      url: '/',
      color: '#1fdaca'
    },

    {
      name: 'ERP 系统',
      icon: 'simple-icons:erpnext',
      url: '/erp/home',
      color: '#3fb27f'
    },
    {
      name: '用户管理',
      icon: 'simple-icons:civicrm',
      url: '/system/user',
      color: '#4daf1bc9'
    },
    {
      name: '操作说明',
      icon: 'fa-solid:hdd',
      url: 'http://fyed.top',
      color: '#1a73e8'
    },
    {
      name: 'AI 大模型',
      icon: 'ri:ai',
      url: '/ai/chat',
      color: '#7c3aed'
    }
  ]
  shortcut = Object.assign(shortcut, data)
}

const getAllApi = async () => {
  getCount(), getNotice(), getShortcut()
  await Promise.all([getWarehouseList()])
  loading.value = false
}

const handleShortcutClick = (url: string) => {
  if (url.includes('http')) {
    window.open(url, '_blank') // 新标签页
  } else {
    router.push(url)
  }
}

onMounted(() => {
  getAllApi()
})
onUnmounted(() => {
  mapDestroy()
})
</script>
<style lang="scss">
.short-cut:nth-child(3n + 1) {
  margin-left: 1.8rem; /* ml-7 */
}
</style>
