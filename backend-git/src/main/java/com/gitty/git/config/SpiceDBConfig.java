package com.gitty.git.config;

import com.authzed.api.v1.PermissionsServiceGrpc;
import com.authzed.api.v1.SchemaServiceGrpc;
import com.authzed.grpcutil.BearerToken;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "spicedb")
public class SpiceDBConfig {

    private static final Logger log = LoggerFactory.getLogger(SpiceDBConfig.class);

    private String endpoint;
    private String presharedKey;
    private String schemaFile;

    @Bean
    public ManagedChannel spiceDBChannel() {
        log.info("Establishing gRPC channel to SpiceDB at {}", endpoint);
        ManagedChannel channel = ManagedChannelBuilder.forTarget(endpoint)
                .usePlaintext()
                .build();
        log.info("SpiceDB gRPC channel created successfully");
        return channel;
    }

    @Bean
    public BearerToken spiceDBBearerToken() {
        return new BearerToken(presharedKey);
    }

    @Bean
    public PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsServiceBlockingStub(
            ManagedChannel spiceDBChannel, BearerToken spiceDBBearerToken) {
        log.info("Creating PermissionsService blocking stub");
        return PermissionsServiceGrpc.newBlockingStub(spiceDBChannel)
                .withCallCredentials(spiceDBBearerToken);
    }

    @Bean
    public SchemaServiceGrpc.SchemaServiceBlockingStub schemaServiceBlockingStub(
            ManagedChannel spiceDBChannel, BearerToken spiceDBBearerToken) {
        log.info("Creating SchemaService blocking stub");
        return SchemaServiceGrpc.newBlockingStub(spiceDBChannel)
                .withCallCredentials(spiceDBBearerToken);
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getPresharedKey() {
        return presharedKey;
    }

    public void setPresharedKey(String presharedKey) {
        this.presharedKey = presharedKey;
    }

    public String getSchemaFile() {
        return schemaFile;
    }

    public void setSchemaFile(String schemaFile) {
        this.schemaFile = schemaFile;
    }
}
