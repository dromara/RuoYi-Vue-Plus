-- ----------------------------
-- 全椒县生态环境局监测设备模拟经纬度回填
-- 适用数据库：MySQL 8
--
-- 背景：
--   污水实时监测接入（2026-09-15-gis-water-quality-pull-acquisition.sql）的 49 个站点
--   当初经纬度留空（见该脚本说明第 4 条），接入平台也不提供坐标，导致这批设备
--   在「监测设备」地图落点、水质专题地图上无法显示。本脚本为其补一批 **模拟** 坐标，
--   仅用于演示与联调，**不代表真实站址**。
--
-- 坐标规则：
--   以 118.308953, 32.116482 为圆心、半径 5km 的圆盘内随机散布；
--   采样遵循面积均匀（r = R*sqrt(u)、θ = 2πv），避免点向圆心聚集；
--   换算取 1° 纬度 ≈ 111.32km，经度按 cos(32.116482°) 折算为
--   94.2846km/°；保留 6 位小数（≈0.1m 精度）。
--   数值由固定随机种子（20260915）生成，**每台设备的坐标是确定的**，重跑结果一致；
--   本批 49 点最远偏移 4.973km，均在 5km 半径内。
--
-- 幂等性：
--   仅回填 LONGITUDE/LATITUDE 为空的设备（`is null` 守卫），重跑影响 0 行；
--   运维后续补录真实坐标后，重跑本脚本也不会覆盖。
--
-- 附带：把这批设备的备注中「经纬度待运维补录」改为「经纬度为模拟值」，避免界面
--   出现「有坐标但仍标注待补录」的自相矛盾；其余备注内容原样保留。
--
-- 影响范围：gis_monitor_device 中 device_brand='QUANJIAO_EPB' 且坐标为空的 49 台设备。
-- ----------------------------

-- ----------------------------
-- 1. 回填模拟经纬度
-- ----------------------------
update gis_monitor_device d
    join (
        select 1762560000000000201 as device_id, 118.268465 as longitude, 32.105626 as latitude
        union all select 1762560000000000202, 118.336253, 32.147208
        union all select 1762560000000000203, 118.31222, 32.14226
        union all select 1762560000000000204, 118.341379, 32.108657
        union all select 1762560000000000205, 118.270245, 32.109162
        union all select 1762560000000000206, 118.317034, 32.133052
        union all select 1762560000000000207, 118.329741, 32.116341
        union all select 1762560000000000208, 118.30302, 32.115876
        union all select 1762560000000000209, 118.273708, 32.110976
        union all select 1762560000000000210, 118.32605, 32.088555
        union all select 1762560000000000211, 118.35371, 32.100379
        union all select 1762560000000000212, 118.334469, 32.109852
        union all select 1762560000000000213, 118.352651, 32.102024
        union all select 1762560000000000214, 118.325043, 32.127174
        union all select 1762560000000000215, 118.31358, 32.114241
        union all select 1762560000000000216, 118.292469, 32.126721
        union all select 1762560000000000217, 118.300666, 32.097184
        union all select 1762560000000000218, 118.266396, 32.11718
        union all select 1762560000000000219, 118.35054, 32.118482
        union all select 1762560000000000220, 118.328238, 32.122486
        union all select 1762560000000000221, 118.271781, 32.114354
        union all select 1762560000000000222, 118.31386, 32.139656
        union all select 1762560000000000223, 118.307814, 32.155074
        union all select 1762560000000000224, 118.263977, 32.093592
        union all select 1762560000000000225, 118.311823, 32.131563
        union all select 1762560000000000226, 118.332141, 32.122874
        union all select 1762560000000000227, 118.273692, 32.149559
        union all select 1762560000000000228, 118.337674, 32.128507
        union all select 1762560000000000229, 118.289505, 32.091251
        union all select 1762560000000000230, 118.266028, 32.121237
        union all select 1762560000000000231, 118.354875, 32.109773
        union all select 1762560000000000232, 118.314816, 32.080476
        union all select 1762560000000000233, 118.302662, 32.160838
        union all select 1762560000000000234, 118.347068, 32.10384
        union all select 1762560000000000235, 118.348236, 32.105895
        union all select 1762560000000000236, 118.297401, 32.120241
        union all select 1762560000000000237, 118.335401, 32.135832
        union all select 1762560000000000238, 118.330078, 32.117656
        union all select 1762560000000000239, 118.331021, 32.078592
        union all select 1762560000000000240, 118.35586, 32.107514
        union all select 1762560000000000241, 118.270496, 32.124844
        union all select 1762560000000000242, 118.347961, 32.105377
        union all select 1762560000000000243, 118.302956, 32.102406
        union all select 1762560000000000244, 118.30173, 32.110497
        union all select 1762560000000000245, 118.312732, 32.152082
        union all select 1762560000000000246, 118.321071, 32.133173
        union all select 1762560000000000247, 118.328092, 32.084285
        union all select 1762560000000000248, 118.289133, 32.09758
        union all select 1762560000000000249, 118.348905, 32.109009
    ) c on c.device_id = d.device_id
set d.longitude = c.longitude,
    d.latitude = c.latitude,
    d.remark = replace(d.remark, '经纬度待运维补录', '经纬度为模拟值（演示用）'),
    d.update_time = sysdate()
where d.del_flag = '0'
  and d.device_brand = 'QUANJIAO_EPB'
  and d.longitude is null
  and d.latitude is null;

-- ----------------------------
-- 2. 自检：应无输出（不存在坐标仍为空、或落点超出 5km 半径的设备）
--    距离用 ST_Distance_Sphere 计算，单位米
-- ----------------------------
select device_id, device_code, device_name, longitude, latitude,
       round(st_distance_sphere(point(longitude, latitude), point(118.308953, 32.116482)) / 1000, 3) as distance_km
from gis_monitor_device
where del_flag = '0'
  and device_brand = 'QUANJIAO_EPB'
  and (longitude is null
       or latitude is null
       or st_distance_sphere(point(longitude, latitude), point(118.308953, 32.116482)) > 5000);
