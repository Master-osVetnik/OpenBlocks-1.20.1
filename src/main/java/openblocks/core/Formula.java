package openblocks.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import openblocks.OpenBlocks;

/**
 * Fórmulas das configurações (subconjunto numérico da calculadora do OpenModsLib): operadores usuais, ** (potência),
 * comparações (1 ou 0), let([a=..., b=...], expr), if(cond, sim, não) e as funções listadas em {@link #call}.
 */
public final class Formula {
	private interface Node {
		double eval(Map<String, Double> vars);
	}

	private final Node root;

	private Formula(Node root) {
		this.root = root;
	}

	/** Compila o texto; devolve null (e avisa no log) se for inválido. */
	public static Formula parse(String text, String what) {
		try {
			final Parser p = new Parser(text);
			final Node node = p.or();
			p.end();
			return new Formula(node);
		} catch (RuntimeException e) {
			OpenBlocks.LOG.warn("Fórmula inválida em {}: '{}' ({})", what, text, e.getMessage());
			return null;
		}
	}

	/** Lança IllegalArgumentException se faltar variável ou função. */
	public double eval(Map<String, Double> vars) {
		return root.eval(vars);
	}

	/** Avalia a fórmula ou, se ela falhar, o valor padrão. */
	public static double evalOr(Formula f, Map<String, Double> vars, java.util.function.DoubleSupplier fallback) {
		if (f != null) {
			try {
				return f.eval(vars);
			} catch (RuntimeException e) {
				OpenBlocks.LOG.debug("Falha ao calcular fórmula", e);
			}
		}
		return fallback.getAsDouble();
	}

	private static double bool(boolean b) {
		return b? 1 : 0;
	}

	private static Node call(String name, List<Node> args) {
		final Function<double[], Double> f;
		int count = 1;
		switch (name) {
			case "rand" -> {
				f = a -> Math.random();
				count = 0;
			}
			case "min", "max" -> {
				if (args.isEmpty()) throw new IllegalArgumentException(name + " sem argumentos");
				count = args.size();
				final boolean min = name.equals("min");
				f = a -> {
					double r = a[0];
					for (double v : a)
						r = min? Math.min(r, v) : Math.max(r, v);
					return r;
				};
			}
			case "abs" -> f = a -> Math.abs(a[0]);
			case "sgn" -> f = a -> Math.signum(a[0]);
			case "sqrt" -> f = a -> Math.sqrt(a[0]);
			case "floor" -> f = a -> Math.floor(a[0]);
			case "ceil" -> f = a -> Math.ceil(a[0]);
			case "round" -> f = a -> Math.rint(a[0]);
			case "exp" -> f = a -> Math.exp(a[0]);
			case "ln" -> f = a -> Math.log(a[0]);
			case "log" -> {
				if (args.size() == 2) {
					count = 2;
					f = a -> Math.log(a[0]) / Math.log(a[1]);
				} else f = a -> Math.log10(a[0]);
			}
			case "sin" -> f = a -> Math.sin(a[0]);
			case "cos" -> f = a -> Math.cos(a[0]);
			case "tan" -> f = a -> Math.tan(a[0]);
			case "atan" -> f = a -> Math.atan(a[0]);
			case "pow" -> {
				count = 2;
				f = a -> Math.pow(a[0], a[1]);
			}
			case "if" -> {
				if (args.size() != 3) throw new IllegalArgumentException("if precisa de 3 argumentos");
				return v -> (args.get(0).eval(v) != 0? args.get(1) : args.get(2)).eval(v);
			}
			default -> throw new IllegalArgumentException("função desconhecida: " + name);
		}
		if (args.size() != count) throw new IllegalArgumentException(name + " espera " + count + " argumento(s)");
		return v -> f.apply(args.stream().mapToDouble(n -> n.eval(v)).toArray());
	}

	private static final class Parser {
		private final String s;
		private int i;

		Parser(String s) {
			this.s = s;
		}

		private void skip() {
			while (i < s.length() && Character.isWhitespace(s.charAt(i)))
				i++;
		}

		private boolean take(String t) {
			skip();
			if (!s.startsWith(t, i)) return false;
			i += t.length();
			return true;
		}

		private void need(String t) {
			if (!take(t)) throw new IllegalArgumentException("esperado '" + t + "' na posição " + i);
		}

		void end() {
			skip();
			if (i != s.length()) throw new IllegalArgumentException("sobra na posição " + i);
		}

		Node or() {
			Node l = and();
			while (take("||")) {
				final Node a = l, b = and();
				l = v -> bool(a.eval(v) != 0 || b.eval(v) != 0);
			}
			return l;
		}

		private Node and() {
			Node l = compare();
			while (take("&&")) {
				final Node a = l, b = compare();
				l = v -> bool(a.eval(v) != 0 && b.eval(v) != 0);
			}
			return l;
		}

		private Node compare() {
			final Node a = sum();
			for (String op : new String[] { "<=", ">=", "==", "!=", "<", ">" })
				if (take(op)) {
					final Node b = sum();
					return switch (op) {
						case "<=" -> v -> bool(a.eval(v) <= b.eval(v));
						case ">=" -> v -> bool(a.eval(v) >= b.eval(v));
						case "==" -> v -> bool(a.eval(v) == b.eval(v));
						case "!=" -> v -> bool(a.eval(v) != b.eval(v));
						case "<" -> v -> bool(a.eval(v) < b.eval(v));
						default -> v -> bool(a.eval(v) > b.eval(v));
					};
				}
			return a;
		}

		private Node sum() {
			Node l = product();
			while (true) {
				final Node a = l;
				if (take("+")) {
					final Node b = product();
					l = v -> a.eval(v) + b.eval(v);
				} else if (take("-")) {
					final Node b = product();
					l = v -> a.eval(v) - b.eval(v);
				} else return l;
			}
		}

		private Node product() {
			Node l = unary();
			while (true) {
				final Node a = l;
				if (take("*")) {
					final Node b = unary();
					l = v -> a.eval(v) * b.eval(v);
				} else if (take("/")) {
					final Node b = unary();
					l = v -> a.eval(v) / b.eval(v);
				} else if (take("%")) {
					final Node b = unary();
					l = v -> a.eval(v) % b.eval(v);
				} else return l;
			}
		}

		private Node unary() {
			if (take("-")) {
				final Node a = unary();
				return v -> -a.eval(v);
			}
			if (take("+")) return unary();
			final Node a = atom();
			if (take("**")) {
				final Node b = unary();
				return v -> Math.pow(a.eval(v), b.eval(v));
			}
			return a;
		}

		private String name() {
			skip();
			final int start = i;
			while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_'))
				i++;
			if (start == i) throw new IllegalArgumentException("nome esperado na posição " + i);
			return s.substring(start, i);
		}

		private Node atom() {
			if (take("(")) {
				final Node n = or();
				need(")");
				return n;
			}
			skip();
			if (i >= s.length()) throw new IllegalArgumentException("fim inesperado");
			final char c = s.charAt(i);
			if (Character.isDigit(c) || c == '.') {
				final int start = i;
				while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.'))
					i++;
				final double value = Double.parseDouble(s.substring(start, i));
				return v -> value;
			}
			final String name = name();
			if (!take("(")) {
				if (name.equals("PI") || name.equals("E")) {
					final double value = name.equals("PI")? Math.PI : Math.E;
					return v -> value;
				}
				return v -> {
					final Double value = v.get(name);
					if (value == null) throw new IllegalArgumentException("variável desconhecida: " + name);
					return value;
				};
			}
			if (name.equals("let")) return let();
			final List<Node> args = new ArrayList<>();
			if (!take(")")) {
				do
					args.add(or());
				while (take(","));
				need(")");
			}
			return call(name, args);
		}

		private Node let() {
			final Map<String, Node> values = new java.util.LinkedHashMap<>();
			need("[");
			do {
				final String var = name();
				need("=");
				values.put(var, or());
			} while (take(","));
			need("]");
			need(",");
			final Node body = or();
			need(")");
			return v -> {
				final Map<String, Double> inner = new HashMap<>(v);
				values.forEach((k, n) -> inner.put(k, n.eval(v)));
				return body.eval(inner);
			};
		}
	}
}
