<template>
  <div class="map-popup-card" :class="themeClass">
    <!-- 头部：带渐变背景和关闭按钮 -->
    <div class="popup-header">
      <div class="header-info">
        <span class="status-dot"></span>
        <span class="title-text" :title="device.name">{{ device.name }}</span>
      </div>
      <button class="close-btn" @click="handleClose" title="关闭">
        <Icon icon="ep:close" />
      </button>
    </div>

    <!-- 内容区域：网格布局 -->
    <div class="popup-body">
      <div class="info-item">
        <Icon icon="ep:location" class="item-icon text-blue-500" />
        <div class="item-content">
          <span class="item-label">设备地址</span>
          <span class="item-value" :title="device.address">{{ device.address || '暂无' }}</span>
        </div>
      </div>

      <div class="info-item">
        <Icon icon="ep:user" class="item-icon text-green-500" />
        <div class="item-content">
          <span class="item-label">负责人员</span>
          <span class="item-value">{{ device.principal || '未分配' }}</span>
        </div>
      </div>

      <div class="info-item">
        <Icon icon="ep:money" class="item-icon text-orange-500" />
        <div class="item-content">
          <span class="item-label">仓储费用</span>
          <span class="item-value price">{{ device.warehousePrice }} <small>元</small></span>
        </div>
      </div>

      <div class="info-item" v-if="device.latitude && device.longitude">
        <Icon icon="ep:coordinate" class="item-icon text-purple-500" />
        <div class="item-content">
          <span class="item-label">地理坐标</span>
          <span class="item-value font-mono text-xs"
            >{{ device.latitude }}, {{ device.longitude }}</span
          >
        </div>
      </div>

      <div class="info-item remark-item" v-if="device.remark">
        <Icon icon="ep:document" class="item-icon text-gray-400 mt-1" />
        <div class="item-content">
          <span class="item-label">备注信息</span>
          <span class="item-value remark-text">{{ device.remark }}</span>
        </div>
      </div>
    </div>

    <!-- <div class="popup-footer"></div> -->
  </div>
</template>

<script setup lang="ts">
import { WarehouseVO } from '@/api/erp/stock/warehouse'
import { computed } from 'vue'

const props = defineProps<{
  device: WarehouseVO
  theme?: 'light' | 'dark' | 'auto'
}>()

const emit = defineEmits<{
  (e: 'close'): void
}>()

// 主题样式类
const themeClass = computed(() => {
  if (props.theme === 'dark') return 'theme-dark'
  if (props.theme === 'light') return 'theme-light'
  // auto：跟随系统/全局主题
  return ''
})

const handleClose = () => {
  emit('close')
}
</script>

<style scoped lang="scss">
$card-width: 280px;
$primary-color: #3b82f6;

// 亮色（默认）
$light-bg: #ffffff;
$light-text-main: #1f2937;
$light-text-secondary: #6b7280;
$light-border: #f1f5f9;
$light-header-bg: linear-gradient(to right, #f8fafc, #ffffff);

// 暗色
$dark-bg: #1f2937;
$dark-text-main: #f9fafb;
$dark-text-secondary: #d1d5db;
$dark-border: #374151;
$dark-header-bg: linear-gradient(to right, #111827, #1f2937);

.map-popup-card {
  position: relative;
  width: $card-width;
  background: $light-bg;
  border-radius: 12px;
  box-shadow:
    0 10px 25px -5px rgba(0, 0, 0, 0.1),
    0 8px 10px -6px rgba(0, 0, 0, 0.1);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  overflow: hidden;
  animation: popup-slide-up 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  user-select: none;
  border: 1px solid $light-border;

  .popup-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: $light-header-bg;
    border-bottom: 1px solid $light-border;

    .header-info {
      display: flex;
      align-items: center;
      gap: 8px;
      min-width: 0;

      .status-dot {
        width: 8px;
        height: 8px;
        background-color: #10b981;
        border-radius: 50%;
        box-shadow: 0 0 0 2px rgba(16, 185, 129, 0.2);
        flex-shrink: 0;
      }

      .title-text {
        font-size: 16px;
        font-weight: 700;
        color: $light-text-main;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }

    .close-btn {
      width: 28px;
      height: 28px;
      border: none;
      background: transparent;
      color: #9ca3af;
      border-radius: 6px;
      cursor: pointer;
      transition: all 0.2s ease;
      display: grid;
      place-items: center;

      &:hover {
        background-color: #fee2e2;
        color: #ef4444;
      }
      svg {
        width: 18px;
        height: 18px;
      }
    }
  }

  .popup-body {
    padding: 16px;
    display: flex;
    flex-direction: column;
    gap: 12px;
    max-height: 300px;
    overflow-y: auto;

    &::-webkit-scrollbar {
      width: 4px;
    }
    &::-webkit-scrollbar-thumb {
      background: #e5e7eb;
      border-radius: 2px;
    }

    .info-item {
      display: flex;
      align-items: flex-start;
      gap: 10px;

      .item-icon {
        width: 20px;
        height: 20px;
        flex-shrink: 0;
        margin-top: 2px;
      }

      .item-content {
        flex: 1;
        display: flex;
        flex-direction: column;
        gap: 2px;
        min-width: 0;

        .item-label {
          font-size: 12px;
          color: $light-text-secondary;
          font-weight: 500;
        }
        .item-value {
          font-size: 14px;
          color: $light-text-main;
          font-weight: 500;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;

          &.price {
            color: #f59e0b;
            font-weight: 700;
            font-size: 15px;
            small {
              font-size: 12px;
              font-weight: 400;
              color: $light-text-secondary;
            }
          }
          &.font-mono {
            font-family: monospace;
            color: #6366f1;
          }
          &.remark-text {
            white-space: normal;
            display: -webkit-box;
            -webkit-line-clamp: 3;
            -webkit-box-orient: vertical;
            overflow: hidden;
            line-height: 1.4;
          }
        }
      }
    }
  }

  .popup-footer {
    height: 4px;
    width: 100%;
    background: linear-gradient(to right, #3b82f6, #8b5cf6, #ec4899);
  }
}

// ====================== 暗色主题 ======================
.dark {
  .map-popup-card {
    background: $dark-bg !important;
    border-color: $dark-border !important;
  }

  .popup-header {
    background: $dark-header-bg !important;
    border-color: $dark-border !important;

    .title-text {
      color: $dark-text-main !important;
    }
    .close-btn {
      color: #9ca3af;
      &:hover {
        background: #4b5563;
        color: #fca5a5;
      }
    }
  }

  .popup-body {
    .info-item {
      .item-content {
        .item-label {
          color: $dark-text-secondary !important;
        }
        .item-value {
          color: $dark-text-main !important;

          &.price small {
            color: $dark-text-secondary !important;
          }
        }
      }
    }
  }
}

@keyframes popup-slide-up {
  from {
    opacity: 0;
    transform: translateY(10px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>
