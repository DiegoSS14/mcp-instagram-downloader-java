package com.instagram.mcp.infrastructure.http;

import com.instagram.mcp.domain.InstagramPostData;

import java.net.URI;

public interface InstagramContentResolver {

    InstagramPostData resolve(URI sourceUrl);
}
