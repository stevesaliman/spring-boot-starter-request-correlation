/*
 * Copyright (c) 2015-2024 the original author or authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");  you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied.  See the License for the specific language governing permissions and limitations
 * under the License.
 */
package net.saliman.spring.request.correlation.support;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.Ordered;

import java.util.ArrayList;
import java.util.List;

/**
 * The request correlation properties.  These properties can be in the application.properties file
 * to override the default behavior of this starter.
 *
 * @author Jakub Narloch
 * @author Stven C. Saliman
 */
@ConfigurationProperties(prefix = "request.correlation")
public class RequestCorrelationProperties {
    /**
     * The priority order of the filter.  Defaults to Ordered.HIGHEST_PRECEDENCE, so the correlating
     * id is set very early in the process, but you may need to override this.  For example, if you
     * use shared sessions via the spring-session project, you need to make sure the request
     * correlation filter comes AFTER the Spring Session filter, or the request correlation filter
     * won't get the right request object and your ids will be wrong.
     */
    private int filterOrder = Ordered.HIGHEST_PRECEDENCE;

    /**
     * The starting point of the filter order property.  This value will be added to the
     * filter-order property to get the actual order.  Defaults to "zero" so that using filter-order
     * by itself gives predictable results. If you want the filter order to be an offset from the
     * Highest Precedence, set the filter-order to the offset, and filter-order-from to
     * "highest_precedence"
     */
    private FilterOrderOffset filterOrderFrom = FilterOrderOffset.ZERO;


    /** Header name for the session id.  Defaults to "X-Session-Id" */
    private String sessionHeaderName = RequestCorrelationConsts.SESSION_HEADER_NAME;
    /** Header name for the request id. Defaults to "X-Request-Id" */
    private String requestHeaderName = RequestCorrelationConsts.REQUEST_HEADER_NAME;

    /**
     * Ant-style path patterns (for example, {@code /management/**}) for requests that should not be
     * correlated.  Patterns are matched against the request path without the context path.  A
     * request that matches any pattern bypasses request correlation entirely: no ids are generated
     * (so the default generator will not create an HTTP session), no interceptors are called, and
     * no headers are added.
     * <p>
     * Because the default id generator creates an HTTP session to get a session id, excluding paths
     * like health checks stops them from creating a session on every call, which matters a lot when
     * sessions are stored in an external store like Hazelcast or Redis.
     * <p>
     * Defaults to an empty list, meaning nothing is excluded.
     */
    private List<String> excludedPaths = new ArrayList<>();

    /**
     * Creates new instance of {@link RequestCorrelationProperties} class.
     */
    public RequestCorrelationProperties() {
    }

    /**
     * @return the current ordering of the request correlation filter.
     */
    public int getFilterOrder() {
        return filterOrder;
    }

    /**
     * @param filterOrder the filter order to use.
     */
    public void setFilterOrder(int filterOrder) {
        this.filterOrder = filterOrder;
    }

    /**
     * Retrieves the name of the correlating session id header.
     *
     * @return the header name
     */
    public String getSessionHeaderName() {
        return sessionHeaderName;
    }

    /**
     * Sets the name of the correlating session id header.
     *
     * @param headerName the header name
     */
    public void setSessionHeaderName(String headerName) {
        this.sessionHeaderName = headerName;
    }

    /**
     * Retrieves the name of the correlating request id header.
     *
     * @return the header name
     */
    public String getRequestHeaderName() {
        return requestHeaderName;
    }

    /**
     * Sets the name of the correlating request id header.
     *
     * @param headerName the header name
     */
    public void setRequestHeaderName(String headerName) {
        this.requestHeaderName = headerName;
    }

    public FilterOrderOffset getFilterOrderFrom() {
        return filterOrderFrom;
    }

    public void setFilterOrderFrom(FilterOrderOffset filterOrderFrom) {
        this.filterOrderFrom = filterOrderFrom;
    }

    /**
     * Retrieves the Ant-style path patterns of the requests that should not be correlated.
     *
     * @return the excluded path patterns
     */
    public List<String> getExcludedPaths() {
        return excludedPaths;
    }

    /**
     * Sets the Ant-style path patterns of the requests that should not be correlated.  The patterns
     * are matched against the request path without the context path.
     *
     * @param excludedPaths the excluded path patterns
     */
    public void setExcludedPaths(List<String> excludedPaths) {
        this.excludedPaths = excludedPaths;
    }
}
