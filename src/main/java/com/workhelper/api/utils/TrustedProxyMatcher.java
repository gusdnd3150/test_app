package com.workhelper.api.utils;


import io.netty.handler.ipfilter.IpFilterRuleType;
import io.netty.handler.ipfilter.IpSubnetFilterRule;
import io.netty.util.NetUtil;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class TrustedProxyMatcher {

    private final List<IpSubnetFilterRule> rules;

    public TrustedProxyMatcher(String trustedProxyCidr) {
        this.rules = Arrays.stream(trustedProxyCidr.split(","))
                .map(String::trim)
                .filter(cidr -> !cidr.isEmpty())
                .map(cidr -> new IpSubnetFilterRule(
                        cidr, IpFilterRuleType.ACCEPT))
                .collect(Collectors.toList());
    }

    public boolean isTrustedProxy(String requestIp) {
        if (requestIp == null || !NetUtil.isValidIpV4Address(requestIp)) {
            return false;
        }
        InetSocketAddress addr = new InetSocketAddress(NetUtil.createInetAddressFromIpAddressString(requestIp), 0);
        return rules.stream().anyMatch(rule -> rule.matches(addr));
    }
}
