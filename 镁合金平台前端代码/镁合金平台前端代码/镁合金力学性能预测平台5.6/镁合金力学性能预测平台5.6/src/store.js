import Vue from "vue";
import Vuex from "vuex";
import user from "./user"; // 把用户头像那个模块导进来

Vue.use(Vuex);

// 弄一个随便导出的 Vuex Store 全局仓库
export default new Vuex.Store({
  modules: {
    user // 顺手把用户状态挂载上去，防崩
  },
  
  state: {
    // 各种表格导入、处理的杂乱状态数据
    dealedData: [],      // 格式化好了的数据
    etableData: [],      // 刚导入进来的表格数据
    imageData: [],       // 图像形式导入的数据
    oneData: [],         // 归一化后的数据
    insertData: [],      // 人工手打塞进来的数据
    
    // 一些开关判定状态
    fileStatus: true,    // 文件上传那一侧的状态开关
    insertStatus: true,  // 手动写数据那一侧的状态开关
    
    // 下面是一堆测温、力学拉伸预测出来的硬性指标结果
    totalData: [],
    strength: [],
    startHard: [],
    yieldstr: []
  },

  mutations: {
    // 各种状态更改的 setter，简单直白就行，懒得整那么花里胡哨的
    getData(state_ref, payload) {
      state_ref.etableData = payload;
    },
    
    dealData(state_ref, payload) {
      state_ref.dealedData = payload;
    },
    
    oneDealData(state_ref, payload) {
      state_ref.oneData = payload;
    },
    
    getInsertData(state_ref, payload) {
      state_ref.insertData = payload;
    },
    
    // 切换文件导入开关，直接取反
    fileStatusChange(state_ref) {
      state_ref.fileStatus = !state_ref.fileStatus;
      console.log("[Store Log] 文件上传开关切换，当前状态 =>", state_ref.fileStatus);
    },
    
    // 切换手输数据开关，也是直接取反
    insertStatusChange(state_ref) {
      state_ref.insertStatus = !state_ref.insertStatus;
    },
    
    // 历史预测指标灌入
    gettotalData(state_ref, payload) {
      state_ref.totalData = payload;
    },
    
    getstartHard(state_ref, payload) {
      state_ref.startHard = payload;
    },
    
    getyieldstr(state_ref, payload) {
      state_ref.yieldstr = payload;
    },
    
    getstrength(state_ref, payload) {
      state_ref.strength = payload;
    }
  }
});