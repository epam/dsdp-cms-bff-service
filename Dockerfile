FROM amazoncorretto:25.0.5-al2023-headless@sha256:2faeeb0fa7486821803a731aa5b80646a2a856437f22077216842447e7ae20c9

ARG AL2023_RELEASE=2023.12.20261211
ENV USER_UID=1001 \
    USER_NAME=cms-bff-service

#hadolint ignore=DL3041
RUN dnf --releasever="${AL2023_RELEASE}" upgrade -y \
    && dnf --releasever="${AL2023_RELEASE}" install -y shadow-utils \
    && groupadd --gid ${USER_UID} ${USER_NAME} \
    && useradd --uid ${USER_UID} --gid ${USER_NAME} --shell /sbin/nologin --no-create-home ${USER_NAME} \
    && dnf remove -y shadow-utils \
    && dnf clean all \
    && rm -rf /var/cache/dnf

WORKDIR /
COPY target/*.jar app.jar
USER ${USER_NAME}
ENTRYPOINT ["/bin/sh", "-c", "java $JAVA_OPTS -jar /app.jar"]
