// store/modules/user.js

const state = {
    // 随性存一个头像 url
    avatar: '', 
};

const mutations = {
    // 随手更新头像数据
    setAvatar(state_data, new_avatar) {
        state_data.avatar = new_avatar;
    },
    // 退出时把各种缓存资料抹平
    clearData(state_data) {
        state_data.avatar = '';
    }
};

const actions = {
    updateAvatar({ commit }, avatar_url) {
        commit('setAvatar', avatar_url);
    },
    // 主框架调用的清除用户Session数据
    clearUserData({ commit }) {
        commit('clearData');
    }
};

export default {
    namespaced: true, // 启用命名空间防冲突
    state,
    mutations,
    actions,
};
