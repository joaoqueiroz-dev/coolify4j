FROM docker:29.1.3-dind@sha256:173f284a4299164772a90f52b373e73e087583c0963f1334c9995f190ef6f3f5

RUN apk upgrade --no-cache && apk add --no-cache openssh-server bash curl git
COPY --chmod=755 target-entrypoint.sh /usr/local/bin/lab-target
ENTRYPOINT ["/usr/local/bin/lab-target"]
