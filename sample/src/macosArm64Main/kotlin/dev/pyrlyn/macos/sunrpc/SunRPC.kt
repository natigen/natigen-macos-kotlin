package dev.pyrlyn.macos.sunrpc

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun rpcSuccessName(): String? = clnt_sperrno(clnt_stat.RPC_SUCCESS)?.toKString()
