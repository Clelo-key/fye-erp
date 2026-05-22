import * as Cesium from 'cesium'
import { mapOptions, MapImageryProvider, MapAnnotationProvider } from './mapConfig'

export const map = shallowRef<Cesium.Viewer | null>(null)

export const mapInit = () => {
  map.value = new Cesium.Viewer('cesiumContainer', mapOptions())

  // 去除双击追踪实体
  map.value.cesiumWidget.screenSpaceEventHandler.removeInputAction(
    Cesium.ScreenSpaceEventType.LEFT_DOUBLE_CLICK
  )

  map.value.imageryLayers.removeAll(true) // true 表示销毁旧图层资源
  // MapImageryProvider.requestImage = requestImage
  // MapAnnotationProvider.requestImage = requestAnnotion
  map.value.imageryLayers.addImageryProvider(MapImageryProvider)
  map.value.imageryLayers.addImageryProvider(MapAnnotationProvider)

  // 初始位置位置:经度，维度，高度
  const destination = Cesium.Cartesian3.fromDegrees(
    107.11693046186514,
    37.949688071372755,
    7604000.932625196
  )

  // 相机的视角
  const orientation = {
    heading: 6.283185307179581, // 航向角（0=正北）
    pitch: -1.5692848102717099, // 俯仰角（-90=垂直向下，-60=斜视）
    roll: 0
  }

  setTimeout(() => {
    if (map.value) {
      map.value.camera.flyTo({
        duration: 3.0, // 飞行持续时间（秒）
        destination,
        orientation
      })
    }
  }, 1500)
  return map
}

export const mapDestroy = () => {
  if (map.value) {
    map.value.imageryLayers.removeAll()
    // 2. 移除所有实体
    map.value.entities.removeAll()
    map.value.destroy()
    map.value = null
  }
}
