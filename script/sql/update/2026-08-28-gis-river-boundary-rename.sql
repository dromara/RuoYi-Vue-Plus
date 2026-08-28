-- GIS 河道中心线字段更名为边界：gis_river.centerline_json 更名为 boundary_json，语义由河道中心线调整为河道边界，原字段不保留。

alter table gis_river change column centerline_json boundary_json text null comment '河道边界JSON';
