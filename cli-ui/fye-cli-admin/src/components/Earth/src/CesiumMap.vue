<template>
  <div id="cesiumContainer"></div>
</template>

<script setup>
import { onMounted, onUnmounted } from 'vue'
import { mapInit, mapDestroy } from './mapInit'
defineOptions({ name: 'CesiumMap' })

onMounted(() => {
  mapInit()
})

onUnmounted(() => {
  mapDestroy()
})
</script>

<style lang="scss" scoped>
#cesiumContainer {
  height: 70vh;
  overflow: hidden;
}

:deep(.cesium-viewer-bottom) {
  display: none;
}
</style>
