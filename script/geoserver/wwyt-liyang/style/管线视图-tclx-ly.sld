<?xml version="1.0" encoding="utf-8"?>
<StyledLayerDescriptor xmlns="http://www.opengis.net/sld" xsi:schemaLocation="http://www.opengis.net/sld http://schemas.opengis.net/sld/1.1.0/StyledLayerDescriptor.xsd" xmlns:ogc="http://www.opengis.net/ogc" xmlns:se="http://www.opengis.net/se" version="1.1.0" xmlns:xlink="http://www.w3.org/1999/xlink" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <NamedLayer>
    <se:Name>tclx-ly</se:Name>
    <UserStyle>
      <se:Name>tclx-ly</se:Name>
      <se:FeatureTypeStyle>
        <!-- 溧阳流向与管线标注合并样式：沿用西湖的市政/小区合并结构及业务配色，通过 gs 字段隔离。 -->
        <!-- DN 与标高都有值时合并为一个碰撞对象；仅有一项时分别使用管线上方或下方的单行标注。 -->
        <!-- 比例尺依据见 map-zoom-scales.md；流向随缩放逐级补充短管段 -->
        <!-- 天地图版沿用 GeoServer OGC 0.28 mm 像素口径，比例尺阈值与通用版一致，不使用 WMTS 的 96 DPI 名义分母。 -->
        <!-- zoom 18 起显示长度大于 10 米的污水管流向 -->
        <!-- 市政规则：gs = 市政。 -->
        <se:Rule>
          <se:Name>市政_污水管_流向_gdcd&gt;10</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>10</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>4000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#734c00</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#734c00</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 20 起补充长度大于 6 米且不超过 10 米的污水管流向 -->
        <se:Rule>
          <se:Name>市政_污水管_流向_6&lt;gdcd&lt;=10</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>10</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#734c00</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#734c00</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 22 起补充长度不超过 6 米的有效污水管流向 -->
        <se:Rule>
          <se:Name>市政_污水管_流向_0&lt;gdcd&lt;=6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>250</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#734c00</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#734c00</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 19 仅显示 DN 时使用底部居中锚点，并与管线保持适当间距 -->
        <se:Rule>
          <se:Name>市政_污水管_DN_zoom19_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>1000</se:MinScaleDenominator>
          <se:MaxScaleDenominator>2000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 此级别不显示 bg，DN 碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 20 长管的 DN 与标高同时显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>市政_污水管_DN与bg两行_zoom20_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起 DN 与标高同步显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>市政_污水管_DN与bg两行_zoom21起_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 20 中等长度管线没有 DN，仅保留标高单行；更大比例尺由两行规则接管 -->
        <se:Rule>
          <se:Name>市政_污水管_bg单行_zoom20_6&lt;gdcd&lt;=12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- bg 优先级低于同级 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- 以下规则仅处理污水管组合标注字段缺失时的回退，不改变原有比例尺和长度门槛。 -->
        <se:Rule>
          <se:Name>市政_污水管_DN单行_zoom20_仅DN_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>bg</ogc:PropertyName>
              </ogc:PropertyIsNull>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_污水管_bg单行_zoom20_仅bg_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:PropertyIsNull>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，碰撞优先级低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_污水管_DN单行_zoom21起_仅DN_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>bg</ogc:PropertyName>
              </ogc:PropertyIsNull>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_污水管_bg单行_zoom21起_仅bg_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:PropertyIsNull>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#734c00</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，碰撞优先级低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 18 起显示长度大于 10 米的雨水管流向 -->
        <se:Rule>
          <se:Name>市政_雨水管_流向_gdcd&gt;10</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>10</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>4000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#002673</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#002673</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 20 起补充长度大于 6 米且不超过 10 米的雨水管流向 -->
        <se:Rule>
          <se:Name>市政_雨水管_流向_6&lt;gdcd&lt;=10</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>10</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#002673</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#002673</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 22 起补充长度不超过 6 米的有效雨水管流向 -->
        <se:Rule>
          <se:Name>市政_雨水管_流向_0&lt;gdcd&lt;=6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>250</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#002673</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#002673</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 19 仅显示 DN 时使用底部居中锚点，并与管线保持适当间距 -->
        <se:Rule>
          <se:Name>市政_雨水管_DN_zoom19_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>1000</se:MinScaleDenominator>
          <se:MaxScaleDenominator>2000</se:MaxScaleDenominator>
          <!-- TextSymbolizer 同原 DN 标注 -->
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 此级别不显示 bg，DN 碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 20 长管的 DN 与标高同时显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>市政_雨水管_DN与bg两行_zoom20_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起 DN 与标高同步显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>市政_雨水管_DN与bg两行_zoom21起_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 20 中等长度管线没有 DN，仅保留标高单行；更大比例尺由两行规则接管 -->
        <se:Rule>
          <se:Name>市政_雨水管_bg单行_zoom20_6&lt;gdcd&lt;=12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- bg 优先级低于同级 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- 以下规则仅处理雨水管组合标注字段缺失时的回退，不改变原有比例尺和长度门槛。 -->
        <se:Rule>
          <se:Name>市政_雨水管_DN单行_zoom20_仅DN_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>bg</ogc:PropertyName>
              </ogc:PropertyIsNull>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_雨水管_bg单行_zoom20_仅bg_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:PropertyIsNull>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，碰撞优先级低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_雨水管_DN单行_zoom21起_仅DN_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>bg</ogc:PropertyName>
              </ogc:PropertyIsNull>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_雨水管_bg单行_zoom21起_仅bg_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:PropertyIsNull>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#002673</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，碰撞优先级低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 18 起显示长度大于 10 米的合流管流向 -->
        <se:Rule>
          <se:Name>市政_合流管_流向_gdcd&gt;10</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>10</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>4000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#780c6f</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 20 起补充长度大于 6 米且不超过 10 米的合流管流向 -->
        <se:Rule>
          <se:Name>市政_合流管_流向_6&lt;gdcd&lt;=10</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>10</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#780c6f</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 22 起补充长度不超过 6 米的有效合流管流向 -->
        <se:Rule>
          <se:Name>市政_合流管_流向_0&lt;gdcd&lt;=6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>250</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#780c6f</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 19 仅显示 DN 时使用底部居中锚点，并与管线保持适当间距 -->
        <se:Rule>
          <se:Name>市政_合流管_DN_zoom19_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>1000</se:MinScaleDenominator>
          <se:MaxScaleDenominator>2000</se:MaxScaleDenominator>
          <!-- TextSymbolizer 同原 DN 标注 -->
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 此级别不显示 bg，DN 碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 20 长管的 DN 与标高同时显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>市政_合流管_DN与bg两行_zoom20_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起 DN 与标高同步显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>市政_合流管_DN与bg两行_zoom21起_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 20 中等长度管线没有 DN，仅保留标高单行；更大比例尺由两行规则接管 -->
        <se:Rule>
          <se:Name>市政_合流管_bg单行_zoom20_6&lt;gdcd&lt;=12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- bg 优先级低于同级 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- 以下规则仅处理合流管组合标注字段缺失时的回退，不改变原有比例尺和长度门槛。 -->
        <se:Rule>
          <se:Name>市政_合流管_DN单行_zoom20_仅DN_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>bg</ogc:PropertyName>
              </ogc:PropertyIsNull>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_合流管_bg单行_zoom20_仅bg_gdcd&gt;12</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>12</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:PropertyIsNull>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，碰撞优先级低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_合流管_DN单行_zoom21起_仅DN_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>bg</ogc:PropertyName>
              </ogc:PropertyIsNull>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <se:Rule>
          <se:Name>市政_合流管_bg单行_zoom21起_仅bg_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gs</ogc:PropertyName>
                <ogc:Literal>市政</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsNull>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:PropertyIsNull>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#780c6f</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Literal>100</ogc:Literal>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，碰撞优先级低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- 小区、单位、企业规则：gs 匹配三类归属，并复用小区流向与标注样式。 -->
        <!-- DN 与标高仅在同时显示的比例尺区间合并为两行标签，避免同一管段的两条标签互相碰撞。 -->
        <!-- 小区规则比市政晚一个 zoom；zoom 21 不显示长度不超过 3 米的管线流向，并保持清晰的业务区分。 -->
        <!-- DN 与标高均为非空有效值时使用组合标注；NULL、空字符串和纯空格均按无值处理，仅有一项时回退为单行标注。 -->
        <!-- 比例尺依据见 map-zoom-scales.md；流向随缩放逐级补充短管段 -->
        <!-- zoom 19 起显示长度大于 5 米的污水管流向 -->
        <se:Rule>
          <se:Name>小区_污水管_流向_gdcd&gt;5</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>5</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>2000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#a87000</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#a87000</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 21 起补充长度大于 3 米且不超过 5 米的污水管流向 -->
        <se:Rule>
          <se:Name>小区_污水管_流向_3&lt;gdcd&lt;=5</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>5</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#a87000</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#a87000</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- 解锁后从 zoom 23 起补充长度不超过 3 米的有效污水管流向 -->
        <se:Rule>
          <se:Name>小区_污水管_流向_0&lt;gdcd&lt;=3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>125</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#a87000</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#a87000</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 20 仅显示 DN 时使用底部居中锚点，并与管线保持适当间距 -->
        <se:Rule>
          <se:Name>小区_污水管_DN_zoom20_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 此级别不显示 bg，DN 碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起 DN 与标高同步显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>小区_污水管_DN与bg两行_zoom21起_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起只有 DN 时，沿用管线上方的单行标注 -->
        <se:Rule>
          <se:Name>小区_污水管_DN单行_zoom21起_仅DN_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
              <ogc:Or>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起只有 bg 时，沿用管线下方的单行标注 -->
        <se:Rule>
          <se:Name>小区_污水管_bg单行_zoom21起_仅bg_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>污水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Or>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#a87000</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>100</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，按管长动态排序且始终低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 19 起显示长度大于 5 米的雨水管流向 -->
        <se:Rule>
          <se:Name>小区_雨水管_流向_gdcd&gt;5</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>5</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>2000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#005ce6</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 21 起补充长度大于 3 米且不超过 5 米的雨水管流向 -->
        <se:Rule>
          <se:Name>小区_雨水管_流向_3&lt;gdcd&lt;=5</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>5</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#005ce6</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- 解锁后从 zoom 23 起补充长度不超过 3 米的有效雨水管流向 -->
        <se:Rule>
          <se:Name>小区_雨水管_流向_0&lt;gdcd&lt;=3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>125</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#005ce6</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 20 仅显示 DN 时使用底部居中锚点，并与管线保持适当间距 -->
        <se:Rule>
          <se:Name>小区_雨水管_DN_zoom20_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <!-- TextSymbolizer 同原 DN 标注 -->
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 此级别不显示 bg，DN 碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起 DN 与标高同步显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>小区_雨水管_DN与bg两行_zoom21起_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起只有 DN 时，沿用管线上方的单行标注 -->
        <se:Rule>
          <se:Name>小区_雨水管_DN单行_zoom21起_仅DN_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
              <ogc:Or>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起只有 bg 时，沿用管线下方的单行标注 -->
        <se:Rule>
          <se:Name>小区_雨水管_bg单行_zoom21起_仅bg_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>雨水管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Or>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#005ce6</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>100</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，按管长动态排序且始终低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 19 起显示长度大于 5 米的合流管流向 -->
        <se:Rule>
          <se:Name>小区_合流管_流向_gdcd&gt;5</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>5</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>2000</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#e600d3</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 21 起补充长度大于 3 米且不超过 5 米的合流管流向 -->
        <se:Rule>
          <se:Name>小区_合流管_流向_3&lt;gdcd&lt;=5</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>5</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#e600d3</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- 解锁后从 zoom 23 起补充长度不超过 3 米的有效合流管流向 -->
        <se:Rule>
          <se:Name>小区_合流管_流向_0&lt;gdcd&lt;=3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:PropertyIsLessThanOrEqualTo>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsLessThanOrEqualTo>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>125</se:MaxScaleDenominator>
          <se:PointSymbolizer>
            <se:Graphic>
              <se:Mark>
                <se:WellKnownName>equilateral_triangle</se:WellKnownName>
                <se:Fill>
                  <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
                </se:Fill>
                <se:Stroke>
                  <se:SvgParameter name="stroke">#e600d3</se:SvgParameter>
                  <se:SvgParameter name="stroke-width">0.5</se:SvgParameter>
                </se:Stroke>
              </se:Mark>
              <se:Size>8</se:Size>
              <se:Rotation>
                <ogc:PropertyName>rotate</ogc:PropertyName>
              </se:Rotation>
            </se:Graphic>
          </se:PointSymbolizer>
        </se:Rule>
        <!-- zoom 20 仅显示 DN 时使用底部居中锚点，并与管线保持适当间距 -->
        <se:Rule>
          <se:Name>小区_合流管_DN_zoom20_gdcd&gt;6</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>6</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MinScaleDenominator>500</se:MinScaleDenominator>
          <se:MaxScaleDenominator>1000</se:MaxScaleDenominator>
          <!-- TextSymbolizer 同原 DN 标注 -->
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 此级别不显示 bg，DN 碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起 DN 与标高同步显示，合并为一个带一个空白行间隔的碰撞对象 -->
        <se:Rule>
          <se:Name>小区_合流管_DN与bg两行_zoom21起_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Function name="Concatenate">
                  <ogc:Literal>DN</ogc:Literal>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:Function>
                <ogc:Function name="Concatenate">
                  <ogc:Literal><![CDATA[

]]></ogc:Literal>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:Function>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.5</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-4</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>1.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 一个空白行控制间距，整组标注水平居中并向下微移；缩小光晕以减少对流向符号的遮挡 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起只有 DN 时，沿用管线上方的单行标注 -->
        <se:Rule>
          <se:Name>小区_合流管_DN单行_zoom21起_仅DN_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
              <ogc:Or>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:Function name="Concatenate">
                <ogc:Literal>DN</ogc:Literal>
                <ogc:PropertyName>dmcc</ogc:PropertyName>
              </ogc:Function>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>0.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>1000</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 DN 参与碰撞时优先保留较长管线 -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
        <!-- zoom 21 起只有 bg 时，沿用管线下方的单行标注 -->
        <se:Rule>
          <se:Name>小区_合流管_bg单行_zoom21起_仅bg_gdcd&gt;3</se:Name>
          <ogc:Filter>
            <ogc:And>
              <ogc:Or>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>小区</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>单位</ogc:Literal>
                </ogc:PropertyIsEqualTo>
                <ogc:PropertyIsEqualTo>
                  <ogc:PropertyName>gs</ogc:PropertyName>
                  <ogc:Literal>企业</ogc:Literal>
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:PropertyIsEqualTo>
                <ogc:PropertyName>gwlx</ogc:PropertyName>
                <ogc:Literal>合流管</ogc:Literal>
              </ogc:PropertyIsEqualTo>
              <ogc:PropertyIsGreaterThan>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
                <ogc:Literal>3</ogc:Literal>
              </ogc:PropertyIsGreaterThan>
              <ogc:Or>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>dmcc</ogc:PropertyName>
                </ogc:PropertyIsNull>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>dmcc</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Or>
              <ogc:Not>
                <ogc:PropertyIsNull>
                  <ogc:PropertyName>bg</ogc:PropertyName>
                </ogc:PropertyIsNull>
              </ogc:Not>
              <ogc:Not>
                <ogc:PropertyIsEqualTo>
                  <ogc:Function name="strTrim">
                    <ogc:PropertyName>bg</ogc:PropertyName>
                  </ogc:Function>
                  <ogc:Literal />
                </ogc:PropertyIsEqualTo>
              </ogc:Not>
            </ogc:And>
          </ogc:Filter>
          <se:MaxScaleDenominator>500</se:MaxScaleDenominator>
          <se:TextSymbolizer>
            <se:Label>
              <ogc:PropertyName>bg</ogc:PropertyName>
            </se:Label>
            <se:Font>
              <se:SvgParameter name="font-family">Arial</se:SvgParameter>
              <se:SvgParameter name="font-size">10</se:SvgParameter>
              <se:SvgParameter name="font-style">normal</se:SvgParameter>
              <se:SvgParameter name="font-weight">bold</se:SvgParameter>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Font>
            <se:LabelPlacement>
              <se:PointPlacement>
                <se:AnchorPoint>
                  <se:AnchorPointX>0.5</se:AnchorPointX>
                  <se:AnchorPointY>1.0</se:AnchorPointY>
                </se:AnchorPoint>
                <se:Displacement>
                  <se:DisplacementX>0</se:DisplacementX>
                  <se:DisplacementY>-7</se:DisplacementY>
                </se:Displacement>
                <se:Rotation>
                  <ogc:Function name="if_then_else">
                    <ogc:Function name="between">
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>90</ogc:Literal>
                      <ogc:Literal>270</ogc:Literal>
                    </ogc:Function>
                    <ogc:Add>
                      <ogc:PropertyName>textrotate</ogc:PropertyName>
                      <ogc:Literal>180</ogc:Literal>
                    </ogc:Add>
                    <ogc:PropertyName>textrotate</ogc:PropertyName>
                  </ogc:Function>
                </se:Rotation>
              </se:PointPlacement>
            </se:LabelPlacement>
            <se:Halo>
              <se:Radius>2.5</se:Radius>
              <se:Fill>
                <se:SvgParameter name="fill">#FFFFFF</se:SvgParameter>
              </se:Fill>
            </se:Halo>
            <se:Fill>
              <se:SvgParameter name="fill">#e600d3</se:SvgParameter>
            </se:Fill>
            <se:Priority>
              <ogc:Add>
                <ogc:Literal>100</ogc:Literal>
                <ogc:PropertyName>gdcd</ogc:PropertyName>
              </ogc:Add>
            </se:Priority>
            <!-- 单行 bg 位于管线下方，按管长动态排序且始终低于 DN -->
            <se:VendorOption name="conflictResolution">true</se:VendorOption>
          </se:TextSymbolizer>
        </se:Rule>
      </se:FeatureTypeStyle>
    </UserStyle>
  </NamedLayer>
</StyledLayerDescriptor>