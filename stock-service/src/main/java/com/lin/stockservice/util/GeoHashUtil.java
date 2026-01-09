package com.lin.stockservice.util;

/**
 * GeoHash 工具类
 * 用于将经纬度编码为 GeoHash 字符串，支持高效的地理位置查询
 */
public class GeoHashUtil {

    private static final String BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz";
    private static final int[] BITS = { 16, 8, 4, 2, 1 };

    /**
     * 将经纬度编码为 GeoHash
     * 
     * @param latitude  纬度
     * @param longitude 经度
     * @param precision 精度（字符数，推荐6-9）
     * @return GeoHash 字符串
     */
    public static String encode(double latitude, double longitude, int precision) {
        if (precision < 1 || precision > 12) {
            precision = 8;
        }

        StringBuilder geoHash = new StringBuilder();
        double[] latRange = { -90.0, 90.0 };
        double[] lonRange = { -180.0, 180.0 };

        boolean isLon = true;
        int bit = 0;
        int ch = 0;

        while (geoHash.length() < precision) {
            if (isLon) {
                double mid = (lonRange[0] + lonRange[1]) / 2;
                if (longitude >= mid) {
                    ch |= BITS[bit];
                    lonRange[0] = mid;
                } else {
                    lonRange[1] = mid;
                }
            } else {
                double mid = (latRange[0] + latRange[1]) / 2;
                if (latitude >= mid) {
                    ch |= BITS[bit];
                    latRange[0] = mid;
                } else {
                    latRange[1] = mid;
                }
            }

            isLon = !isLon;

            if (bit < 4) {
                bit++;
            } else {
                geoHash.append(BASE32.charAt(ch));
                bit = 0;
                ch = 0;
            }
        }

        return geoHash.toString();
    }

    /**
     * 默认精度编码（8位，约19米误差）
     */
    public static String encode(double latitude, double longitude) {
        return encode(latitude, longitude, 8);
    }

    /**
     * 获取 GeoHash 相邻区块（用于扩展查询范围）
     * 返回 8 个相邻区块 + 自身
     */
    public static String[] getNeighbors(String geoHash) {
        if (geoHash == null || geoHash.isEmpty()) {
            return new String[0];
        }

        // 简化实现：返回前缀匹配的范围
        // 实际生产环境可使用更精确的相邻计算
        int len = geoHash.length();
        if (len <= 1) {
            return new String[] { geoHash };
        }

        // 返回不同精度的前缀用于范围查询
        String prefix = geoHash.substring(0, len - 1);
        return new String[] {
                geoHash,
                prefix + "0", prefix + "1", prefix + "2", prefix + "3",
                prefix + "4", prefix + "5", prefix + "6", prefix + "7",
                prefix + "8", prefix + "9", prefix + "b", prefix + "c",
                prefix + "d", prefix + "e", prefix + "f", prefix + "g",
                prefix + "h", prefix + "j", prefix + "k", prefix + "m",
                prefix + "n", prefix + "p", prefix + "q", prefix + "r",
                prefix + "s", prefix + "t", prefix + "u", prefix + "v",
                prefix + "w", prefix + "x", prefix + "y", prefix + "z"
        };
    }

    /**
     * 根据距离获取推荐的 GeoHash 精度
     * 
     * @param radiusMeters 搜索半径（米）
     * @return 推荐精度
     */
    public static int getPrecisionForRadius(double radiusMeters) {
        // GeoHash 精度与距离误差对应关系
        // 精度 4: ±20km
        // 精度 5: ±2.4km
        // 精度 6: ±610m
        // 精度 7: ±76m
        // 精度 8: ±19m
        if (radiusMeters > 20000)
            return 4;
        if (radiusMeters > 2400)
            return 5;
        if (radiusMeters > 610)
            return 6;
        if (radiusMeters > 76)
            return 7;
        return 8;
    }

    /**
     * 计算两点之间的距离（Haversine 公式）
     * 
     * @return 距离（米）
     */
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371000; // 地球半径（米）

        double latRad1 = Math.toRadians(lat1);
        double latRad2 = Math.toRadians(lat2);
        double deltaLat = Math.toRadians(lat2 - lat1);
        double deltaLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                Math.cos(latRad1) * Math.cos(latRad2) *
                        Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c;
    }

    /**
     * 格式化距离显示
     */
    public static String formatDistance(double distanceMeters) {
        if (distanceMeters < 1000) {
            return String.format("%.0fm", distanceMeters);
        } else {
            return String.format("%.1fkm", distanceMeters / 1000);
        }
    }
}
