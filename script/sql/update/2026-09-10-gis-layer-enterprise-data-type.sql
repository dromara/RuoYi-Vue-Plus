-- ----------------------------------------------------------------------------
-- SHP 导入支持排水户(enterprise)数据类型：gis_layer_data_type 字典补充"排水户"选项
-- 配套后端：ShpFileParser 新增 enterprise 解析分支（同名多面聚合）、
--          GisEnterpriseServiceImpl.importShpEnterprises 按名称匹配更新/新增并重建关联关系
-- ----------------------------------------------------------------------------

delete from sys_dict_data where dict_type = 'gis_layer_data_type' and dict_value = 'enterprise';

insert into sys_dict_data values(1762520000000000274, 4, '排水户', 'enterprise', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户数据');
