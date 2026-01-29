import { ref, watch } from 'vue';
export const isTreeShow = ref(false);
export const isDev = import.meta.env.MODE === 'development';
export const isProd = import.meta.env.MODE === 'production';
export const isFontTest = import.meta.env.MODE === 'test';
// export const publicPath = import.meta.env.BASE_URL; // Vite
export const publicPath = import.meta.env.VITE_APP_BASE; // Vite
export const toggleTree = () => {
    isTreeShow.value = !isTreeShow.value;
};
