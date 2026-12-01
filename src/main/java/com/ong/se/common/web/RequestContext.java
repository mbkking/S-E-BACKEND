// Classe Java RequestContext du backend S&E.
package com.ong.se.common.web;

public final class RequestContext {

	public record Context(String requestId, String correlationId) {
	}

	private static final ThreadLocal<Context> HOLDER = new ThreadLocal<>();

	private RequestContext() {
	}

	static void set(Context context) {
		HOLDER.set(context);
	}

	static void clear() {
		HOLDER.remove();
	}

	public static Context current() {
		Context context = HOLDER.get();
		return context != null ? context : new Context(null, null);
	}

	public static String requestId() {
		return current().requestId();
	}

	public static String correlationId() {
		return current().correlationId();
	}
}
