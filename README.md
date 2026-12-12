# Spring Cloud Request Correlation

A Spring Cloud starter for easy request correlation ids

## News
**January 19, 2024** Version 3.0.0 now supports Spring Boot version 3, and adds support for 
WebClients.

**June 17, 2019**  Version 2.0.0 now supports Spring Boot version 2, and adds
two new properties for controlling the position of the Request Correlation
Filter so that this project can play nicely with the spring-session project.

**April 11, 2019**  Version 1.1.2 is a minor release that updated the Gradle
wrapper from the long obsolete 2.9 version.  It also uses Gradle's new 
publishing mechanism to publish its artifacts.

**December 9, 2017** Version 1.1.1 now uses the custom header names correctly
when they are changed in the application properties, with thanks to Mohamed
El-Habib (@mohamed-el-habib)

**June 27, 2017** Version 1.1.0 of this starter now works with Spring Boot 1.4 
and 1.5. to use this starter with spring boot 1.3, you will need version 1.0.0.

## Features

This project is derived from Jakub Narloch's  jmnarloch/request-correlation-spring-cloud-starter
project.  It adds the notion of a correlating session id in addition to the correlating request id.

This starter allows you to uniquely identify and track your request by passing  `X-Request-Id` and
`X-Session-Id` headers across remote calls. 

The Request id is meant to track a single request across multiple collaborating service calls.

The Session id is meant to track multiple requests made by a user across an application.

For example, if a user logs into an application, requests an object from the  server, then saves
the modified version of the object, the "find" request and the "save" request will have different
request ids, but the same session id. 

## Setup

Add the Spring Boot starter to your project:

```groovy
dependencies {
  implementation "net.saliman:spring-boot-starter-request-correlation:3.0.0"
}
```

This will make sure incoming requests have a correlating request id and session id.  To propagate
the ids to outgoing requests to collaborating services, add dependencies for the kind of calls you
make:

If you use Feign:
```groovy
dependencies {
  implementation "org.springframework.cloud:spring-cloud-starter-openfeign:${feignVersion}"
  implementation "io.github.openfeign:feign-hc5:${feignHttpVersion}"
}

```

If you use Spring WebClients:
```groovy
dependencies {
  implementation "org.springframework.boot:spring-boot-starter-webflux:${springBootVersion}"
}
```

If you use Spring RestTemplates:
```groovy
dependencies {
  implementation "org.springframework.boot:spring-boot-starter-web:${springBootVersion}"  
}
```

## Usage

To use this starter, annotate every Spring Boot / Cloud Application with the 
`@EnableRequestCorrelation` annotation.  If the application makes outgoing requests to collaborating
services, the application will need to use a Spring managed Feign Client, WebClient.Builder, or
RestTemplate.  An example of an application that uses all of the above is:

```java
@EnableRequestCorrelation
@SpringBootApplication
public class Application {
    @Autowired
    private WebClient.builder webClientBuilder;
    
    @Autowired 
    private RestTemplate restTemplate;
    
    @Autowired
    private MyFeignClient feignClient;
}
```

In practice, the beans from above would go in serivces that are making outgoing requsts.  You don't
need all three beans in your services, only the ones you use in your application.

## Properties

You can configure fallowing options:

```yaml
request:
  correlation:
    # sets the position in the filter chain for the Request Correlation Filter (Ordered.HIGHEST_PRECEDENCE by default)
    filter-order: 102
    # sets the starting position for the filter order. Defaults to "zero"
    filter-order-from: highest_precedence
    # sets the header name to be used for session identification (X-Session-Id by default)
    session-header-name: X-Session-Id
    # sets the header name to be used for request identification (X-Request-Id by default)
    request-header-name: X-Request-Id
    # Ant-style paths that bypass request correlation entirely (empty by default)
    excluded-paths:
      - /management/**
    client:
      http:
        # enables the RestTemplate header propagation (true by default)
        enabled: true
      feign:
        # enables the Fegin header propagation (true by default)
        enabled: true

```

The `excluded-paths` property is a list of Ant-style patterns that are matched against the request
path, without the context path.  Requests that match any pattern bypass the filter completely: no
ids are generated, no interceptors are called, and no headers are added.  This is useful for health
checks and other management calls.  Because the default id generator creates an HTTP session to get
a session id, excluding these paths keeps health checks from creating a session on every call,
which matters a lot when sessions are stored in an external store like Hazelcast or Redis.

Note that the above example shows a configuration that will put the Request Correlation filter after
the Spring Session filter (at highest precedence + 102).  Failing to set these values will result in
the Request Correlation filter getting the wrong request object, since the Spring Session filter
hasn't run yet, and the ids will be wrong.

## How does it work?

The annotation will auto register servlet filter that will process any inbound  request and
correlate it with unique identifier.  If it finds Feign in the classpath, it registers a Feign
interceptor.  If it finds Spring's RestTemplate in the classpath, it creates an interceptor for 
Rest Templates.  If it finds Spring's WebClient in the classpath, it creates WebClientCustomizer
that will be used in any Spring WebClient.Builder.

Bean creation for each client type can be disabled with the appropriate setting in the 
application.yml file.

## Retrieving the request identifier

You can retrieve the current request id within any request bound thread through 
`RequestCorrelationUtils.getCurrentRequestId`.  You can retrieve the current session id through
`RequestCorrelationUtils.getCurrentSessionId`

## Propagation

Besides that you will also have transparent integration with following:

* RestTemplate - any Spring configured `RestTemplate` will be automatically
  populated with the request id.
* WebClient - any Spring configured `WebClient.Builder` will automatically contain a filter that
  populates WebClient requests with the request and session id.
* Feign clients - similarly a request interceptor is being registered for Feign
  clients

## Applications

The extension itself simply gives you means to propagate the information. How you use it is up to
you.

For instance, you can apply this information to your logging MDC map. You can achieve that by
registering `RequestCorrelationInterceptor` bean. The `RequestCorrelationInterceptor` gives you only
an entry point so that any fallowing operation would be able to access the correlation identifier.
You may also use Spring's 
[HandlerInterceptor](http://docs.spring.io/spring/docs/current/javadoc-api/org/springframework/web/servlet/HandlerInterceptor.html)
and set the value there.

For example:

```java
@Bean
public RequestCorrelationInterceptor correlationLoggingInterceptor() {
    return new RequestCorrelationInterceptor() {
        @Override
        public void afterCorrelationIdSet(String sessionId, String requestId) {
            MDC.put("httpSessionId", sessionId);
            MDC.put("httpRequestId", requestId);
        }
    };
}
```

If you are using Vnd.errors you can use that as your logref value

```java
@ExceptionHandler
public ResponseEntity error(Exception ex) {

    final VndError vndError = new VndError(RequestCorrelationUtils.getCurrentCorrelationId(), ex.getMessage());

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .header(HttpHeaders.CONTENT_TYPE, "application/vnd.error+json")
            .body(vndError);
}
```

Another use case is to save that with your Spring Boot Actuator's audits when you implement custom
`AuditEventRepository`.

## License

Apache 2.0
