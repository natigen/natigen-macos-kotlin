package dev.pyrlyn.macos.rdma

import kotlinx.cinterop.*

// librdma has no x86_64 slice, so a call here would break the legacy x64 link of this sample.
@OptIn(ExperimentalForeignApi::class)
fun globalIdLayoutMatches(): Boolean = sizeOf<ibv_gid>() == 16L && sizeOf<ibv_grh>() == 40L
