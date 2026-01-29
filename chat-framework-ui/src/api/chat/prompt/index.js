import request from '@/axios';

export const getPage = (current, size, params) => {
    return request({
        url: '/prompt/page',
        method: 'get',
        params: {
            ...params,
            current,
            size,
        },
    });
};

export const getList = params => {
    return request({
        url: '/prompt/list',
        method: 'get',
        params: {
            ...params,
        },
    });
};

export const remove = ids => {
    return request({
        url: '/prompt/remove',
        method: 'post',
        params: {
            ids,
        },
    });
};

export const add = row => {
    return request({
        url: '/prompt/save',
        method: 'post',
        data: row,
    });
};

export const update = row => {
    return request({
        url: '/prompt/update',
        method: 'post',
        data: row,
    });
};

export const submit = row => {
    return request({
        url: '/prompt/submit',
        method: 'post',
        data: row,
    });
};

export const getDetail = id => {
    return request({
        url: '/prompt/detail',
        method: 'get',
        params: {
            id,
        },
    });
};

export const getAllMenuPrompt = () => {
    return request({
        url: '/prompt/getAllMenuPrompt',
        method: 'get',
    });
};

export const getPromptListByMenu = (menuId, menuPath) => {
    return request({
        url: '/prompt/info',
        method: 'get',
        params: {
            menuId,
            menuPath,
        },
    });
};

export const bind = (menuId, promptId, sort) => {
    return request({
        url: '/prompt/bind',
        method: 'post',
        params: {
            menuId,
            promptId,
            sort,
        },
    });
};

export const unbind = (menuId, promptId) => {
    return request({
        url: '/prompt/unbind',
        method: 'post',
        params: {
            menuId,
            promptId,
        },
    });
};

export const getBindedMenuIds = promptId => {
    return request({
        url: '/prompt/getBindedMenuIds',
        method: 'get',
        params: {
            promptId,
        },
    });
};

export const savePromptMenuBind = (promptId, addMenuIds, delMenuIds) => {
    return request({
        url: '/prompt/savePromptMenuBind',
        method: 'post',
        data: { promptId, addMenuIds, delMenuIds },
    });
};
