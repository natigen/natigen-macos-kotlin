pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
dependencyResolutionManagement { repositories { mavenCentral() } }
rootProject.name = "macos-kmp-bindings"
include(":corefoundation", ":coregraphics", ":coreservices", ":lsm", ":colorsync", ":pcsc", ":openal", ":opencl", ":discrecording", ":ldap", ":kerberos", ":tcl", ":directoryservice", ":hitoolbox", ":coremediaio", ":vda", ":netfs", ":foundation", ":appkit", ":sqlite", ":xslt", ":editline", ":menu", ":expat", ":applearchive", ":tidy", ":exslt", ":curl", ":icu", ":ffi", ":apr", ":macho", ":fat", ":spatial", ":netsnmp", ":appleexr", ":xmltree", ":ldaputf8", ":saslversion", ":ldapschema", ":xar", ":permissions", ":sample")
