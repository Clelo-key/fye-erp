<!-- ERP 仓库表单 -->
<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      v-loading="formLoading">
      <el-form-item label="仓库名称" prop="name">
        <el-input v-model="formData.name" placeholder="请输入仓库名称" />
      </el-form-item>
      <el-form-item label="仓库地址" prop="address">
        <el-autocomplete
          v-model="formData.address"
          :fetch-suggestions="querySearchWarehouseAddress"
          :trigger-on-focus="false"
          clearable
          class="w-50"
          placeholder="请输入仓库地址"
          @select="handleSelect">
          <template #default="{ item }">
            <!-- <div class="value">{{ addressNameProcess(item as AddressInfo) }}</div> -->
            <div class="value">{{ addressNameProcess(item as AddressInfo) }}</div>
          </template>
        </el-autocomplete>
        <!-- <el-input v-model="formData.address" placeholder="请输入仓库地址" /> -->
      </el-form-item>

      <div class="flex">
        <el-form-item label="经纬度" prop="longitude">
          <el-input v-model="formData.longitude" style="max-width: 600px" disabled>
            <template #prepend>经度:</template>
          </el-input>
        </el-form-item>
        <el-form-item label-width="20px" prop="latitude">
          <el-input v-model="formData.latitude" style="max-width: 600px" disabled>
            <template #prepend>纬度:</template>
          </el-input>
        </el-form-item>
      </div>

      <el-form-item label="仓库状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio
            v-for="dict in getIntDictOptions(DICT_TYPE.COMMON_STATUS)"
            :key="dict.value"
            :value="dict.value">
            {{ dict.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="仓储费" prop="warehousePrice">
        <el-input-number
          v-model="formData.warehousePrice"
          placeholder="请输入仓储费，单位：元/天"
          :min="0"
          :precision="2"
          class="!w-1/1" />
      </el-form-item>
      <el-form-item label="搬运费" prop="truckagePrice">
        <el-input-number
          v-model="formData.truckagePrice"
          placeholder="请输入搬运费，单位：元"
          :min="0"
          :precision="2"
          class="!w-1/1" />
      </el-form-item>
      <el-form-item label="负责人" prop="principal">
        <el-input v-model="formData.principal" placeholder="请输入负责人" />
      </el-form-item>
      <el-form-item label="排序" prop="sort">
        <el-input-number
          v-model="formData.sort"
          placeholder="请输入排序"
          :precision="0"
          class="!w-1/1" />
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input type="textarea" v-model="formData.remark" placeholder="请输入备注" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="submitForm" type="primary" :disabled="formLoading">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>
<script setup lang="ts">
import { getIntDictOptions, DICT_TYPE } from '@/utils/dict'
import { WarehouseApi, WarehouseVO } from '@/api/erp/stock/warehouse'
import { CommonStatusEnum } from '@/utils/constants'
import { debounce } from 'lodash-es'
import { getAddressByKey } from '@/api/system/token'

/** ERP 仓库表单 */
defineOptions({ name: 'WarehouseForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改

interface FormData {
  id: number | undefined
  name: string | undefined
  address: string | undefined
  sort: number | undefined
  remark: string | undefined
  principal: string | undefined
  warehousePrice: number | undefined
  truckagePrice: number | undefined
  status: number | undefined
  latitude: number | undefined
  longitude: number | undefined
}
const formData = ref<FormData>({
  id: undefined,
  name: undefined,
  address: undefined,
  sort: undefined,
  remark: undefined,
  principal: undefined,
  warehousePrice: undefined,
  truckagePrice: undefined,
  status: undefined,
  latitude: undefined,
  longitude: undefined
})
const formRules = reactive({
  name: [{ required: true, message: '仓库名称不能为空', trigger: 'blur' }],
  sort: [{ required: true, message: '排序不能为空', trigger: 'blur' }],
  status: [{ required: true, message: '开启状态不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref

const _querySearchWarehouseAddress = debounce(async (queryString: string, cb: any) => {
  // call callback function to return suggestions
  try {
    const results = await getAddressByKey({ key: queryString })
    console.log(results)
    cb(results)
  } catch (error) {
    // 可以选择在出错时调用回调返回空数组，或者添加错误处理回调
    cb([])
  }
}, 1000)

const querySearchWarehouseAddress = (queryString: string, cb: any) => {
  _querySearchWarehouseAddress(queryString, cb)
}

interface AddressInfo {
  /**
   * 行政区划代码 (例如: 510116)
   */
  adCode: string

  /**
   * 详细地址 (例如: 华府大道一段1蓝润置地广场T3公寓17F1702)
   */
  address: string

  /**
   * 所属区域全称 (例如: 四川省成都市双流区)
   */
  district: string

  /**
   * 唯一标识 ID (例如: SCXT6QTK472U)
   */
  id: string

  /**
   * 经纬度坐标字符串，格式为 "经度,纬度" (例如: "104.064725,30.528252")
   */
  location: string

  /**
   * 名称/关键字 (例如: 成都)
   */
  name: string

  /**
   * 类型代码 (例如: 220100)
   */
  typeCode: string
}

const addressNameProcess = (addressName: AddressInfo) => {
  if (!addressName) return '未知'
  return addressName.district + addressName.name
}

const handleSelect = (item: Record<string, any>) => {
  if (!item.location) return
  const [latStr, lngStr] = item.location.split(',')
  formData.value.latitude = parseFloat(latStr)
  formData.value.longitude = parseFloat(lngStr)
  formData.value.address = addressNameProcess(item)
}

/** 打开弹窗 */
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = t('action.' + type)
  formType.value = type
  resetForm()
  // 修改时，设置数据
  if (id) {
    formLoading.value = true
    try {
      formData.value = await WarehouseApi.getWarehouse(id)
    } finally {
      formLoading.value = false
    }
  }
}
defineExpose({ open }) // 提供 open 方法，用于打开弹窗

/** 提交表单 */
const emit = defineEmits(['success']) // 定义 success 事件，用于操作成功后的回调
const submitForm = async () => {
  // 校验表单
  await formRef.value.validate()
  // 经纬度去除多余小数位
  if (formData.value.latitude && formData.value.longitude) {
    formData.value.latitude = parseFloat(formData.value.latitude.toFixed(6))
    formData.value.longitude = parseFloat(formData.value.longitude.toFixed(6))
  }
  // 提交请求
  try {
    const data = formData.value as unknown as WarehouseVO
    if (formType.value === 'create') {
      await WarehouseApi.createWarehouse(data)
      message.success(t('common.createSuccess'))
    } else {
      await WarehouseApi.updateWarehouse(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    // 发送操作成功的事件
    emit('success')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    name: undefined,
    address: undefined,
    sort: undefined,
    remark: undefined,
    principal: undefined,
    warehousePrice: undefined,
    truckagePrice: undefined,
    status: CommonStatusEnum.ENABLE,
    latitude: undefined,
    longitude: undefined
  }
  formRef.value?.resetFields()
}
</script>
