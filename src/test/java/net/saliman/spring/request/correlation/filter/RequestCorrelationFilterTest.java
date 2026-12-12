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
package net.saliman.spring.request.correlation.filter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import net.saliman.spring.request.correlation.api.CorrelationIdGenerator;
import net.saliman.spring.request.correlation.api.RequestCorrelation;
import net.saliman.spring.request.correlation.api.RequestCorrelationInterceptor;
import net.saliman.spring.request.correlation.generator.DefaultIdGenerator;
import net.saliman.spring.request.correlation.support.RequestCorrelationConsts;
import net.saliman.spring.request.correlation.support.RequestCorrelationProperties;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;

/**
 * Tests the {@link RequestCorrelationFilter} class.
 *
 * @author Jakub Narloch
 */
public class RequestCorrelationFilterTest {

    private RequestCorrelationFilter instance;

    private CorrelationIdGenerator generator = new DefaultIdGenerator();

    private List<RequestCorrelationInterceptor> interceptors = new ArrayList<>();

    private RequestCorrelationProperties properties = new RequestCorrelationProperties();

    @Before
    public void setUp() throws Exception {

        instance = new RequestCorrelationFilter(generator, interceptors, properties);
    }

    @Test
    public void shouldInitiateCorrelationId() throws IOException, ServletException {

        // given
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final MockFilterChain chain = new MockFilterChain();

        // when
        instance.doFilter(request, response, chain);

        // then
        assertNotNull(request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME));
        assertNotNull(((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.SESSION_HEADER_NAME));
        assertNotNull(((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.REQUEST_HEADER_NAME));
    }

    @Test
    public void shouldUseExistingCorrelationId() throws IOException, ServletException {

        // given
        final String sessionId = UUID.randomUUID().toString();
        final String requestId = UUID.randomUUID().toString();
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final MockFilterChain chain = new MockFilterChain();

        request.addHeader(RequestCorrelationConsts.SESSION_HEADER_NAME, sessionId);
        request.addHeader(RequestCorrelationConsts.REQUEST_HEADER_NAME, requestId);

        // when
        instance.doFilter(request, response, chain);

        // then
        final Object requestCorrelation = request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME);
        assertNotNull(requestCorrelation);
        assertEquals(requestId, ((RequestCorrelation) requestCorrelation).getRequestId());

        String header = ((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.SESSION_HEADER_NAME);
        assertNotNull(header);
        assertEquals(sessionId, header);
        header = ((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.REQUEST_HEADER_NAME);
        assertNotNull(header);
        assertEquals(requestId, header);
    }

    @Test
    public void shouldUseCustomHeader() throws IOException, ServletException {

        // given
        final String sessionHeaderName = "X-SessionTraceId";
        final String requestHeaderName = "X-RequestTraceId";
        final String sessionId = UUID.randomUUID().toString();
        final String requestId = UUID.randomUUID().toString();
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final MockFilterChain chain = new MockFilterChain();

        request.addHeader(sessionHeaderName, sessionId);
        request.addHeader(requestHeaderName, requestId);
        properties.setSessionHeaderName(sessionHeaderName);
        properties.setRequestHeaderName(requestHeaderName);

        // when
        instance.doFilter(request, response, chain);

        // then
        final Object requestCorrelation = request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME);
        assertNotNull(requestCorrelation);
        assertEquals(requestId, ((RequestCorrelation) requestCorrelation).getRequestId());

        String header = ((HttpServletRequest) chain.getRequest()).getHeader(sessionHeaderName);
        assertNotNull(header);
        assertEquals(sessionId, header);
        header = ((HttpServletRequest) chain.getRequest()).getHeader(requestHeaderName);
        assertNotNull(header);
        assertEquals(requestId, header);
    }

    @Test
    public void shouldInvokeInterceptor() throws IOException, ServletException {

        // given
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final MockFilterChain chain = new MockFilterChain();

        final RequestCorrelationInterceptor interceptor = mock(RequestCorrelationInterceptor.class);
        interceptors.add(interceptor);

        // when
        instance.doFilter(request, response, chain);

        // then
        final String sessionId = ((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.SESSION_HEADER_NAME);
        final String requestId = ((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.REQUEST_HEADER_NAME);
        final RequestCorrelation correlationIds = (RequestCorrelation) request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME);
        assertNotNull(sessionId);
        assertNotNull(requestId);
        assertNotNull(correlationIds);
        assertEquals(sessionId, correlationIds.getSessionId());
        assertEquals(requestId, correlationIds.getRequestId());

        verify(interceptor).afterCorrelationIdSet(sessionId, requestId);
        verify(interceptor).cleanUp(sessionId, requestId);
    }

    @Test
    public void shouldBypassExcludedPath() throws IOException, ServletException {

        // given
        final CorrelationIdGenerator mockGenerator = mock(CorrelationIdGenerator.class);
        final RequestCorrelationInterceptor interceptor = mock(RequestCorrelationInterceptor.class);
        interceptors.add(interceptor);
        properties.setExcludedPaths(Arrays.asList("/management/**"));
        instance = new RequestCorrelationFilter(mockGenerator, interceptors, properties);
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/management/health");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final MockFilterChain chain = new MockFilterChain();

        // when
        instance.doFilter(request, response, chain);

        // then
        verifyZeroInteractions(mockGenerator);
        verify(interceptor, never()).afterCorrelationIdSet(anyString(), anyString());
        verify(interceptor, never()).cleanUp(anyString(), anyString());
        assertNull(request.getSession(false));
        assertNull(request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME));
        assertSame(request, chain.getRequest());
    }

    @Test
    public void shouldStillCorrelateNonExcludedPath() throws IOException, ServletException {

        // given
        properties.setExcludedPaths(Arrays.asList("/management/**"));
        instance = new RequestCorrelationFilter(generator, interceptors, properties);
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/things");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final MockFilterChain chain = new MockFilterChain();

        // when
        instance.doFilter(request, response, chain);

        // then
        assertNotSame(request, chain.getRequest());
        assertNotNull(request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME));
        assertNotNull(((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.SESSION_HEADER_NAME));
        assertNotNull(((HttpServletRequest) chain.getRequest()).getHeader(RequestCorrelationConsts.REQUEST_HEADER_NAME));
    }

    @Test
    public void shouldExcludeNestedManagementPaths() throws IOException, ServletException {

        // given
        properties.setExcludedPaths(Arrays.asList("/management/**"));
        instance = new RequestCorrelationFilter(generator, interceptors, properties);

        for ( String uri : Arrays.asList("/management/health", "/management/health/liveness") ) {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
            final MockFilterChain chain = new MockFilterChain();

            // when
            instance.doFilter(request, new MockHttpServletResponse(), chain);

            // then
            assertSame(uri, request, chain.getRequest());
            assertNull(uri, request.getSession(false));
        }
    }

    @Test
    public void shouldStripContextPathBeforeMatching() throws IOException, ServletException {

        // given
        properties.setExcludedPaths(Arrays.asList("/management/**"));
        instance = new RequestCorrelationFilter(generator, interceptors, properties);
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/app/management/health");
        request.setContextPath("/app");
        final MockFilterChain chain = new MockFilterChain();

        // when
        instance.doFilter(request, new MockHttpServletResponse(), chain);

        // then
        assertSame(request, chain.getRequest());
        assertNull(request.getSession(false));
    }

    @Test
    public void shouldExcludeWhenAnyPatternMatches() throws IOException, ServletException {

        // given
        properties.setExcludedPaths(Arrays.asList("/management/**", "/status", "/static/*.css"));
        instance = new RequestCorrelationFilter(generator, interceptors, properties);

        for ( String uri : Arrays.asList("/management/health", "/status", "/static/site.css") ) {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
            final MockFilterChain chain = new MockFilterChain();

            // when
            instance.doFilter(request, new MockHttpServletResponse(), chain);

            // then
            assertSame(uri, request, chain.getRequest());
        }
    }

    @Test
    public void shouldExcludeNothingByDefault() throws IOException, ServletException {

        // given
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/management/health");
        final MockFilterChain chain = new MockFilterChain();

        // when
        instance.doFilter(request, new MockHttpServletResponse(), chain);

        // then
        assertNotSame(request, chain.getRequest());
        assertNotNull(request.getAttribute(RequestCorrelationConsts.ATTRIBUTE_NAME));
    }
}
