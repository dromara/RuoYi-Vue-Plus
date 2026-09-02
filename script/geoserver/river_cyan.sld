<?xml version="1.0" encoding="UTF-8"?>
<!-- ============================================================================
     河道标注样式 river_cyan —— 注释参考版
     ----------------------------------------------------------------------------
     说明：
     - 本文件是“带注释的参考版本”，用于理解样式里每个属性的含义，方便后续修改。
     - 实际部署到 GeoServer 的样式（nandaGIS 工作区 / river_cyan）不含注释——
       GeoServer 保存 SLD 时会重新序列化并自动剥掉 XML 注释，属正常现象。
     - 修改流程：改好本文件 → 通过 GeoServer 图层预览/UI 或 REST 上传生效
       （REST 上传：PUT /geoserver/rest/workspaces/nandaGIS/styles/river_cyan
        Content-Type: application/vnd.ogc.sld+xml）
     - 对应图层：nandaGIS:qj_hd（河道面），名称字段：名称_nam
     ============================================================================ -->
<sld:StyledLayerDescriptor xmlns:sld="http://www.opengis.net/sld" xmlns:ogc="http://www.opengis.net/ogc" version="1.0.0">
  <sld:NamedLayer>
    <!-- 样式名称，需与 GeoServer 中创建的样式名一致（否则校验不过） -->
    <sld:Name>river_cyan</sld:Name>
    <sld:UserStyle>
      <sld:Name>river_cyan</sld:Name>
      <!-- Title：样式显示名，会出现在 GeoServer 样式列表里 -->
      <sld:Title>河道面样式</sld:Title>
      <sld:FeatureTypeStyle>
        <sld:Name>label</sld:Name>

        <!-- ============================================================
             Rule 1：窄长河道 → 标注沿河道走向放置（LinePlacement）
             ============================================================ -->
        <sld:Rule>
          <!-- 规则名，仅用于标识，不参与渲染逻辑 -->
          <sld:Name>thin_river_line_label</sld:Name>

          <!-- 过滤条件：Shape_Area / Shape_Leng < 0.0005（平均宽度很小的面，即“窄河”）。
               Shape_Area = 面面积(度²)、Shape_Leng = 周长(度)，两者相除 ≈ 平均宽度。
               宽度小于 0.0005°（约 55m）判为窄河走本规则；
               否则（水库、池塘等面状水体）走 Rule 2 的 ElseFilter。 -->
          <ogc:Filter>
            <ogc:PropertyIsLessThan>
              <ogc:Div>
                <ogc:PropertyName>Shape_Area</ogc:PropertyName>
                <ogc:PropertyName>Shape_Leng</ogc:PropertyName>
              </ogc:Div>
              <ogc:Literal>0.0005</ogc:Literal>
            </ogc:PropertyIsLessThan>
          </ogc:Filter>

          <!-- 河道面本身的样式（填充色 + 描边） -->
          <sld:PolygonSymbolizer>
            <!-- fill = 面填充颜色（青色） -->
            <sld:Fill><sld:CssParameter name="fill">#21E0E1</sld:CssParameter></sld:Fill>
            <!-- stroke = 描边颜色（深青色，勾出河道边界） -->
            <sld:Stroke><sld:CssParameter name="stroke">#178A8B</sld:CssParameter></sld:Stroke>
          </sld:PolygonSymbolizer>

          <!-- 文字标注 -->
          <sld:TextSymbolizer>
            <!-- Label = 要显示的字段；名称_nam 是 DBF 里的河道名称字段 -->
            <sld:Label><ogc:PropertyName>名称_nam</ogc:PropertyName></sld:Label>
            <sld:Font>
              <!-- font-family：字体族列表，按顺序取第一个能用的
                   （Linux 上装 fonts-noto-cjk 后有 Noto Sans CJK SC；Windows 上装微软雅黑可用） -->
              <sld:CssParameter name="font-family">Noto Sans CJK SC, WenQuanYi Zen Hei, sans-serif</sld:CssParameter>
              <!-- font-size：字号（像素），随地图缩放成比例变化；14 为常规大小，可调 -->
              <sld:CssParameter name="font-size">14</sld:CssParameter>
              <!-- font-weight：bold = 加粗，让字在浅色河面上更醒目；normal = 常规 -->
              <sld:CssParameter name="font-weight">bold</sld:CssParameter>
            </sld:Font>
            <sld:LabelPlacement>
              <!-- LinePlacement：标注沿河道边界线方向排布（河道标注的标准做法）。
                   注意：对窄长面【必须】用这个——PointPlacement 在窄面上会因锚点失效而不渲染。
                   本规则的 <ogc:Filter> 保证只有窄河进来，所以这里放心用 LinePlacement。 -->
              <sld:LinePlacement>
                <!-- PerpendicularOffset：文字离边界线的垂直偏移（像素）。
                     3 = 稍微离开河道边线，避免文字压线；0 = 紧贴线 -->
                <sld:PerpendicularOffset>3</sld:PerpendicularOffset>
              </sld:LinePlacement>
            </sld:LabelPlacement>
            <!-- Halo = 文字外圈光晕（黑底半透明），保证在浅色/深色底图上都可读 -->
            <sld:Halo>
              <!-- Radius = 光晕厚度（像素） -->
              <sld:Radius>2</sld:Radius>
              <sld:Fill>
                <sld:CssParameter name="fill">#000000</sld:CssParameter>
                <!-- fill-opacity = 光晕不透明度，0~1；0.7 = 半透明 -->
                <sld:CssParameter name="fill-opacity">0.7</sld:CssParameter>
              </sld:Fill>
            </sld:Halo>
            <!-- 文字颜色 -->
            <sld:Fill><sld:CssParameter name="fill">#FFFFFF</sld:CssParameter></sld:Fill>

            <!-- VendorOption（GeoServer 扩展选项，非 SLD 标准，只在 GeoServer 生效） -->
            <!-- followLine = true：文字逐字贴合河道走向旋转显示 -->
            <sld:VendorOption name="followLine">true</sld:VendorOption>
            <!-- repeat = 150：长河每隔 150px 重复标注一次；值越小重复越密，越大越疏 -->
            <sld:VendorOption name="repeat">150</sld:VendorOption>
            <!-- goodnessOfFit = 0：不管文字与河道贴合度如何都强制渲染。
                 默认值 0.5 会把贴不好的窄河标签丢掉（本图层已实测踩坑），务必保持 0 -->
            <sld:VendorOption name="goodnessOfFit">0</sld:VendorOption>
            <!-- maxAngleDelta = 90：河道拐角超过 90° 时文字断行分段，避免贴不上弯 -->
            <sld:VendorOption name="maxAngleDelta">90</sld:VendorOption>
          </sld:TextSymbolizer>
        </sld:Rule>

        <!-- ============================================================
             Rule 2：面状水体（水库/池塘等）→ 标注居中放置（PointPlacement）
             ElseFilter：Rule 1 不匹配的所有要素走这里
             ============================================================ -->
        <sld:Rule>
          <sld:Name>area_center_label</sld:Name>
          <!-- ElseFilter：没有 Filter 时命中“不满足其他规则条件”的全部要素 -->
          <sld:ElseFilter/>

          <!-- 河道面样式：与 Rule 1 一致（青色填充 + 深青描边） -->
          <sld:PolygonSymbolizer>
            <sld:Fill><sld:CssParameter name="fill">#21E0E1</sld:CssParameter></sld:Fill>
            <sld:Stroke><sld:CssParameter name="stroke">#178A8B</sld:CssParameter></sld:Stroke>
          </sld:PolygonSymbolizer>

          <sld:TextSymbolizer>
            <!-- 显示河道名称字段 -->
            <sld:Label><ogc:PropertyName>名称_nam</ogc:PropertyName></sld:Label>
            <sld:Font>
              <sld:CssParameter name="font-family">Noto Sans CJK SC, WenQuanYi Zen Hei, sans-serif</sld:CssParameter>
              <sld:CssParameter name="font-size">14</sld:CssParameter>
              <sld:CssParameter name="font-weight">bold</sld:CssParameter>
            </sld:Font>
            <sld:LabelPlacement>
              <!-- PointPlacement：文字放在面的几何中心，适合水库/池塘等块状面 -->
              <sld:PointPlacement/>
            </sld:LabelPlacement>
            <!-- 文字光晕：同 Rule 1 -->
            <sld:Halo>
              <sld:Radius>2</sld:Radius>
              <sld:Fill>
                <sld:CssParameter name="fill">#000000</sld:CssParameter>
                <sld:CssParameter name="fill-opacity">0.7</sld:CssParameter>
              </sld:Fill>
            </sld:Halo>
            <!-- 文字颜色 -->
            <sld:Fill><sld:CssParameter name="fill">#FFFFFF</sld:CssParameter></sld:Fill>
            <!-- maxDisplacement = 60：允许文字在中心点附近最多移动 60px 避让，防止标签重叠 -->
            <sld:VendorOption name="maxDisplacement">60</sld:VendorOption>
          </sld:TextSymbolizer>
        </sld:Rule>

      </sld:FeatureTypeStyle>
    </sld:UserStyle>
  </sld:NamedLayer>
</sld:StyledLayerDescriptor>
