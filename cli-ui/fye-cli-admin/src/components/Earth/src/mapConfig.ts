import * as Cesium from 'cesium'
import { config } from '@/config/axios/config'
import { getAccessToken } from '@/utils/auth'

const MapImageUrl = new Cesium.Resource({
  url: `${config.base_url}/system/token/map/img/{z}/{x}/{y}`,
  headers: {
    Authorization: getAccessToken()
  }
})

const MapAnnotationUrl = new Cesium.Resource({
  url: `${config.base_url}/system/token/map/cia/{z}/{x}/{y}`,
  headers: {
    Authorization: getAccessToken()
  }
})

export const MapImageryProvider = new Cesium.UrlTemplateImageryProvider({
  url: MapImageUrl
})

// // 加载地图影像注记
export const MapAnnotationProvider = new Cesium.UrlTemplateImageryProvider({
  url: MapAnnotationUrl
})

// 地图配置项
export const mapOptions = () => {
  return {
    showRenderLoopErrors: true,
    navigationHelpButton: false, //帮助按钮
    sceneModePicker: false,
    animation: false, //动画控制，默认true
    baseLayerPicker: false, //地图切换控件(底图以及地形图)是否显示,默认显示true
    fullscreenButton: false, //全屏按钮,默认显示true
    geocoder: false, //地名查找,默认true
    timeline: false, //时间线,默认true
    vrButton: false, //双屏模式,默认不显示false
    homeButton: false, //主页按钮，默认true
    infoBox: false, //点击要素之后显示的信息,默认true
    selectionIndicator: false, //选中元素显示,默认true
    sceneMode: Cesium.SceneMode.SCENE3D, //二三维切换，默认Cesium.SceneMode.SCENE3D,
    mapMode2D: Cesium.MapMode2D.INFINITE_SCROLL,
    shouldAnimate: false,
    // terrainProvider: false,
    imageryProvider: new Object()
  }
}
