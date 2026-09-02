<?xml version="1.0" encoding="UTF-8"?>
<StyledLayerDescriptor xmlns="http://www.opengis.net/sld" xmlns:ogc="http://www.opengis.net/ogc" xmlns:xlink="http://www.w3.org/1999/xlink" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" version="1.0.0" xsi:schemaLocation="http://www.opengis.net/sld http://schemas.opengis.net/sld/1.0.0/StyledLayerDescriptor.xsd">
  <NamedLayer>
    <Name>vectorline</Name>
    <UserStyle>
      <Title>Single arrow at line center with pipe_diameter and material labels</Title>
      <FeatureTypeStyle>
        <!-- ===== 规则1：远景只画主干管（scale>=60000，约z13及更远）===== -->
        <!-- 阈值调整：管径>=500，想更稀改成600或800 -->
        <Rule>
          <ogc:Filter>
            <ogc:PropertyIsGreaterThanOrEqualTo>
              <ogc:PropertyName>pipe_diameter</ogc:PropertyName>
              <ogc:Literal>500</ogc:Literal>
            </ogc:PropertyIsGreaterThanOrEqualTo>
          </ogc:Filter>
          <MinScaleDenominator>60000</MinScaleDenominator>
          <LineSymbolizer>
            <Stroke>
              <CssParameter name="stroke">#FF6996</CssParameter>
              <CssParameter name="stroke-width">2</CssParameter>
            </Stroke>
          </LineSymbolizer>
        </Rule>
        <!-- ===== 规则1b：近景画全部管线（scale<60000，约z14起）===== -->
        <Rule>
          <MinScaleDenominator>0</MinScaleDenominator>
          <MaxScaleDenominator>60000</MaxScaleDenominator>
          <LineSymbolizer>
            <Stroke>
              <CssParameter name="stroke">#FF6996</CssParameter>
              <CssParameter name="stroke-width">2</CssParameter>
            </Stroke>
          </LineSymbolizer>
        </Rule>
        <!-- ===== 规则2：中间箭头（带标注） ===== -->
        <Rule>
          <MinScaleDenominator>0</MinScaleDenominator>
          <MaxScaleDenominator>2000</MaxScaleDenominator>
          <!-- 箭头符号 -->
          <PointSymbolizer>
            <Geometry>
              <ogc:Function name="centroid">
                <ogc:PropertyName>the_geom</ogc:PropertyName>
              </ogc:Function>
            </Geometry>
            <Graphic>
              <Mark>
                <WellKnownName>shape://oarrow</WellKnownName>
                <Stroke>
                  <CssParameter name="stroke">#FF6996</CssParameter>
                  <CssParameter name="stroke-width">2</CssParameter>
                </Stroke>
              </Mark>
              <Size>30</Size>
              <Rotation>
                <ogc:Add>
                  <ogc:Function name="toDegrees">
                    <ogc:Function name="atan2">
                      <ogc:Sub>
                        <ogc:Function name="getX">
                          <ogc:Function name="startPoint">
                            <ogc:PropertyName>the_geom</ogc:PropertyName>
                          </ogc:Function>
                        </ogc:Function>
                        <ogc:Function name="getX">
                          <ogc:Function name="endPoint">
                            <ogc:PropertyName>the_geom</ogc:PropertyName>
                          </ogc:Function>
                        </ogc:Function>
                      </ogc:Sub>
                      <ogc:Sub>
                        <ogc:Function name="getY">
                          <ogc:Function name="startPoint">
                            <ogc:PropertyName>the_geom</ogc:PropertyName>
                          </ogc:Function>
                        </ogc:Function>
                        <ogc:Function name="getY">
                          <ogc:Function name="endPoint">
                            <ogc:PropertyName>the_geom</ogc:PropertyName>
                          </ogc:Function>
                        </ogc:Function>
                      </ogc:Sub>
                    </ogc:Function>
                  </ogc:Function>
                  <ogc:Literal>90</ogc:Literal>
                </ogc:Add>
              </Rotation>
            </Graphic>
          </PointSymbolizer>
        </Rule>
        <Rule>
          <MinScaleDenominator>0</MinScaleDenominator>
          <MaxScaleDenominator>2000</MaxScaleDenominator>
          <TextSymbolizer>
            <Label>
              <ogc:PropertyName>material</ogc:PropertyName>
              <ogc:Function name="strSubstring">
                <ogc:PropertyName>pipe_diameter</ogc:PropertyName>
                <ogc:Literal>0</ogc:Literal>
                <ogc:Function name="strIndexOf">
                  <ogc:PropertyName>pipe_diameter</ogc:PropertyName>
                  <ogc:Literal>.</ogc:Literal>
                </ogc:Function>
              </ogc:Function>
            </Label>
            <Fill>
              <CssParameter name="fill">#FF6996</CssParameter>
            </Fill>
            <VendorOption name="group">yes</VendorOption>
          </TextSymbolizer>
        </Rule>
      </FeatureTypeStyle>
    </UserStyle>
  </NamedLayer>
</StyledLayerDescriptor>
