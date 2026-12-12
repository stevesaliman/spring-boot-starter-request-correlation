Changes for 3.1.0
=================
- Added the `request.correlation.excluded-paths` property, a list of Ant-style
  path patterns (matched against the request path without the context path)
  that bypass request correlation entirely.  Matching requests get no ids, no
  headers, and no interceptor calls, and the default id generator won't create
  an HTTP session for them.  This is useful for health checks, especially when
  sessions are stored in an external store like Hazelcast or Redis.

Changes for 3.0.0
=================
- Updated the project to support Spring Boot 3

Changes for 1.1.2
=================
- Updated the Gradle Wrapper to version 5.3 and changed the gradle publishing
  mechanism to use the newer maven-publish plugin.
  
Changes for 1.1.1
=================
- Fixed a bug that ignored custom header names in the application properties,
  with thanks to @mohamed-el-habib (#1)

Changes for 1.1.0
=================
- Updated the dependencies to work with Spring Boot 1.4 and 1.5.

Changes for 1.0.0
=================
- Initial release of my fork, added a Session Id to the headers in addition to
the Request Id.

