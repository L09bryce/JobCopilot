package com.careerpilot.jobs.adapter;

import com.careerpilot.jobs.application.JobPageFetchException;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;

@Component
public class JobPageUrlValidator {
    public URI validate(String value) {
        if (value == null || value.length() > 2048) {
            throw new JobPageFetchException("Job page URL is missing or too long");
        }
        URI uri;
        try {
            uri = URI.create(value).normalize();
        } catch (IllegalArgumentException ex) {
            throw new JobPageFetchException("Job page URL is invalid", ex);
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null || uri.getUserInfo() != null
                || uri.getFragment() != null
                || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new JobPageFetchException("Only absolute HTTP(S) job page URLs are allowed");
        }
        if ((uri.getPort() != -1 && uri.getPort() != 80 && uri.getPort() != 443)
                || isIpLiteral(host) || host.equalsIgnoreCase("localhost")
                || host.toLowerCase(Locale.ROOT).endsWith(".localhost")
                || host.toLowerCase(Locale.ROOT).endsWith(".local")) {
            throw new JobPageFetchException("Job page URL must use a public website host");
        }
        validatePublicDns(host);
        return uri;
    }

    private void validatePublicDns(String host) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new JobPageFetchException("Job page host did not resolve");
            }
            for (InetAddress address : addresses) {
                if (!isPublicAddress(address)) {
                    throw new JobPageFetchException("Job page host resolves to a restricted network");
                }
            }
        } catch (UnknownHostException ex) {
            throw new JobPageFetchException("Job page host could not be resolved", ex);
        }
    }

    private boolean isPublicAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            return first != 0 && first != 10 && first != 127 && first < 224
                    && !(first == 100 && second >= 64 && second <= 127)
                    && !(first == 169 && second == 254)
                    && !(first == 172 && second >= 16 && second <= 31)
                    && !(first == 192 && (second == 0 || second == 168))
                    && !(first == 198 && (second == 18 || second == 19 || second == 51))
                    && !(first == 203 && second == 0);
        }
        if (address instanceof Inet6Address) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            return (first & 0xfe) != 0xfc
                    && !(first == 0x20 && second == 0x01 && (bytes[2] & 0xff) == 0x0d
                    && (bytes[3] & 0xff) == 0xb8);
        }
        return false;
    }

    private boolean isIpLiteral(String host) {
        return host.contains(":") || host.matches("[0-9.]+");
    }
}
