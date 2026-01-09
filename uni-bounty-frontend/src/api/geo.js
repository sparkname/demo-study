import request from './request'

/**
 * 地理位置服务 (LBS) API
 */
export const geoApi = {
    /**
     * 获取附近任务
     * @param {number} latitude 纬度
     * @param {number} longitude 经度
     * @param {number} radius 搜索半径（米），默认2000
     * @param {number} limit 返回数量，默认20
     */
    getNearbyTasks(latitude, longitude, radius = 2000, limit = 20) {
        return request.get('/geo/nearby', {
            params: { latitude, longitude, radius, limit }
        })
    },

    /**
     * 计算两点之间的距离
     */
    calculateDistance(lat1, lon1, lat2, lon2) {
        return request.get('/geo/distance', {
            params: { lat1, lon1, lat2, lon2 }
        })
    },

    /**
     * 生成 GeoHash
     */
    getGeoHash(latitude, longitude, precision = 8) {
        return request.get('/geo/geohash', {
            params: { latitude, longitude, precision }
        })
    },

    /**
     * 同步任务位置到缓存（管理用）
     */
    syncLocations() {
        return request.post('/geo/sync')
    }
}

/**
 * 获取当前用户位置
 * @returns {Promise<{latitude: number, longitude: number}>}
 */
export function getCurrentLocation() {
    return new Promise((resolve, reject) => {
        if (!navigator.geolocation) {
            reject(new Error('浏览器不支持地理位置'))
            return
        }

        navigator.geolocation.getCurrentPosition(
            (position) => {
                resolve({
                    latitude: position.coords.latitude,
                    longitude: position.coords.longitude,
                    accuracy: position.coords.accuracy
                })
            },
            (error) => {
                let msg = '获取位置失败'
                switch (error.code) {
                    case error.PERMISSION_DENIED:
                        msg = '用户拒绝了位置请求'
                        break
                    case error.POSITION_UNAVAILABLE:
                        msg = '位置信息不可用'
                        break
                    case error.TIMEOUT:
                        msg = '获取位置超时'
                        break
                }
                reject(new Error(msg))
            },
            {
                enableHighAccuracy: true,
                timeout: 10000,
                maximumAge: 60000 // 缓存1分钟
            }
        )
    })
}

/**
 * 格式化距离显示
 * @param {number} meters 距离（米）
 * @returns {string} 格式化后的距离文本
 */
export function formatDistance(meters) {
    if (meters == null) return ''
    if (meters < 1000) {
        return `${Math.round(meters)}m`
    } else {
        return `${(meters / 1000).toFixed(1)}km`
    }
}
