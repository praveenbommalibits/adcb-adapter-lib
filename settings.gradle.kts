rootProject.name = "adcb-adapter-lib"

include(
    "adapter-commons",
    "adapter-spi",
    "adapter-client-starter",
    "adapter-gateway-service",
    "adapter-config-service",
    "adapter-protocol-rest",
    "adapter-protocol-grpc",
    "adapter-transform-core",
    "adapter-security",
    "adapter-protocol-proxy",
    "adapter-protocol-soap"
)

//include("adapter-protocol-soap")
//include("adapter-protocol-proxy")