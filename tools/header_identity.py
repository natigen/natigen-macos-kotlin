"""Convert relative SDK KLIB header metadata to discovery inventory identities."""
import re


# WebKit, JavaScriptCore, SafariServices and AuthenticationServices live in a cryptex; the SDK paths in
# Frameworks are links to it, and KLIB manifests record the resolved location.
CRYPTEX = 'System/Cryptexes/OS/'


def sdk_header_identity(path):
    path = path.removeprefix(CRYPTEX)
    if path.startswith('usr/include/'):
        return ('standalone', 'usr/include', path.removeprefix('usr/include/'))
    if path.startswith('System/Library/Frameworks/') and '/Headers/' in path and '/PrivateFrameworks/' not in path:
        owner = '/'.join(re.findall(r'(?:^|/)([^/]+)\.framework/', path))
        if owner:
            return ('framework', owner, path.rsplit('/Headers/', 1)[1])
    return None
