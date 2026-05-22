// 引入 Vue 3 核心 API
import { createVNode, render, VNode } from 'vue'
// 引入弹窗组件（Vue 3 单文件组件）
import Bubble from './Bubble.vue'
// 引入 lodash 节流函数
import { throttle } from 'lodash-es'
// 直接导入 Cesium 核心实例（自动识别内置类型）
import { Viewer, Cartesian3, SceneTransforms, defined } from 'cesium'
import { WarehouseVO } from '@/api/erp/stock/warehouse'

// 存储弹窗实例相关信息（替代原 vmInstanceArray）
let popupInstance: InfoWindow | null = null

export default class InfoWindow {
  // 定义类属性的类型（全部使用 Cesium 内置类型）
  private viewer: Viewer
  private device: WarehouseVO
  private position: { x: number; y: number }
  private vnode: VNode | null
  private el: HTMLElement | null
  private throttlePostRender: ((...args: any[]) => void) | null

  constructor(val: Viewer, device: WarehouseVO) {
    this.viewer = val
    this.device = device
    this.position = {
      x: device.latitude,
      y: device.longitude
    }
    this.vnode = null
    this.el = null
    this.throttlePostRender = null

    // 先关闭已存在的弹窗（保证唯一）
    if (popupInstance) {
      popupInstance.windowClose()
    }

    // ========== Vue 3 核心：创建并挂载弹窗组件 ==========
    // 1. 定义组件 props
    const props = {
      device,
      // 绑定关闭事件（传给子组件）
      onClose: () => this.windowClose()
    }

    // 2. 创建虚拟节点（替代 Vue.extend + new 实例）
    this.vnode = createVNode(
      Bubble, // 要渲染的组件
      props // 组件 props（包含事件）
    )

    // 3. 手动挂载到 Cesium 容器（替代 $mount + appendChild）
    const container = val.cesiumWidget.container
    render(this.vnode, container)

    // 4. 保存弹窗 DOM 元素（方便后续修改样式）
    this.el = this.vnode.el as HTMLElement

    // 标记当前弹窗实例
    popupInstance = this || null

    // 绑定 Cesium 帧渲染事件
    this.addPostRender()
  }

  // 绑定 Cesium 帧渲染事件
  private addPostRender(): void {
    // 确保 postRender 方法存在
    if (typeof this.postRender !== 'function') return

    // 定义节流函数（绑定 this 确保指向当前实例）
    this.throttlePostRender = throttle(this.postRender.bind(this), 300)
    // 给 Cesium 帧渲染事件绑定回调
    this.viewer.scene.postRender.addEventListener(this.throttlePostRender, this)
  }

  // 动态更新弹窗位置和显示状态
  private postRender(): void {
    if (!this.el || !this.viewer) return

    const canvasHeight = this.viewer.scene.canvas.height
    const windowPosition = new Cartesian3()
    const gisPosition = Cartesian3.fromDegrees(this.position.x, this.position.y, 0)

    // 获取屏幕坐标
    SceneTransforms.worldToWindowCoordinates(this.viewer.scene, gisPosition, windowPosition)

    if (!defined(windowPosition)) return

    // 1. 更新位置

    this.el.style.bottom = `${canvasHeight - windowPosition.y + 330}px`
    this.el.style.left = `${windowPosition.x - this.el.offsetWidth / 2 + 170}px`

    const camerPosition = this.viewer.camera.position
    let height = this.viewer.camera.positionCartographic.height
    height += this.viewer.scene.globe.ellipsoid.maximumRadius
    if (
      Cartesian3.distance(camerPosition, gisPosition) < height &&
      this.viewer.camera.positionCartographic.height < 50000000
    ) {
      this.el.style.display = 'block'
    } else {
      this.el.style.display = 'none'
    }
  }

  // 关闭弹窗并清理资源（Vue 3 销毁逻辑）
  public windowClose(): void {
    // // 1. 从 DOM 中卸载组件）
    if (this.vnode && this.vnode.el?.parentNode) {
      render(null, this.vnode.el.parentNode)
      this.vnode = null
      this.el = null
    }
    // // 2. 移除 Cesium 事件监听（避免内存泄漏）
    if (this.throttlePostRender) {
      if (!this.viewer) return
      this.viewer.scene.postRender.removeEventListener(this.throttlePostRender, this)
      this.throttlePostRender = null
    }
    // // 3. 清空实例标记（避免引用残留）
    // if (popupInstance === this) {
    //   popupInstance = null
    // }
  }
}
