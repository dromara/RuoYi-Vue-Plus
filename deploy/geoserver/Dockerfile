ARG BASE_IMAGE=docker.osgeo.org/geoserver:2.28.2
FROM ${BASE_IMAGE}
USER root
RUN apt-get update \
    && apt-get install -y --no-install-recommends fonts-noto-cjk fonts-dejavu-core fontconfig \
    && fc-cache -f \
    && rm -rf /var/lib/apt/lists/*
COPY migration-entrypoint.sh /opt/gis-entrypoint.sh
ENTRYPOINT ["bash", "/opt/gis-entrypoint.sh"]
