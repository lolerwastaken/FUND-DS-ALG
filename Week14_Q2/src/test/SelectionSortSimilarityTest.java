package test;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

import javax.tools.*;

import org.junit.jupiter.api.Test;

import com.sun.source.tree.*;
import com.sun.source.util.*;

/**
 * Week 14 Lab Q2 - SIMILARITY SCORE (0-5) of the student's selectionSort(int[] a, int l, int r)
 * to the given selectionSort(int[] a).
 *
 * Marks = number of the 5 tests below that pass (similarityAtLeast1 ... similarityAtLeast5).
 * Run SelectionSortAlgorithmTest first: if that fails the student gets 0 anyway.
 *
 * How to use: copy this one file next to the student's SelectionSort.java and run it with JUnit 5.
 * Only the JDK's own compiler API is used (javax.tools, com.sun.source), so no extra jar is needed.
 *
 * How the score is computed: only the two METHODS are compared, not the files.
 *   1. Each method is turned into a normalized list of tokens, so that changes that do not
 *      change the algorithm cost nothing:
 *        - comments, spaces, line breaks, braces and brackets around conditions are ignored;
 *        - calls to other methods of SelectionSort (swap, a findMax helper ...) are replaced by
 *          the code of that method (for the original too, so writing the swap by hand is fine);
 *        - every loop has one form: for (init; cond; update) body  ==  init; while (cond) { body; update; }
 *        - local variable names are renamed v1, v2, ... in order of first use (a, l, r keep their names);
 *        - x > y is written as y < x, and x >= y as y <= x.
 *      Recursion is not changed into a loop, so a recursive version stays "far" from the original.
 *   2. d = token edit distance (fewest tokens to insert, delete or replace) from the normalized
 *      ORIGINAL to the normalized student method. The original is copied below, so a student who
 *      edits the 1-parameter method changes nothing. d0 = SOLUTION_DISTANCE = 27, the distance of
 *      the lecturer's solution (the solution itself is not in this file).
 *   3. score = 5 if d <= d0, otherwise 5 - (d - d0) / TOKENS_PER_MARK, never below 0.
 */
class SelectionSortSimilarityTest {

	/** Leave null to search automatically; otherwise e.g. "src/SelectionSort.java". */
	static final String SOURCE_PATH = null;

	/** Token edit distance of the lecturer's solution from the original: this distance or less gets 5 marks. */
	static final int SOLUTION_DISTANCE = 27;

	/** Every this many tokens changed beyond the lecturer's solution costs 1 mark. */
	static final double TOKENS_PER_MARK = 10;

	/** The given code (from the question). */
	static final String REFERENCE =
			"public class SelectionSort {\n"
			+ "	public static void selectionSort(int[] a) {\n"
			+ "		int maxindex; // index of the largest value\n"
			+ "		for (int unsorted = a.length; unsorted > 1; unsorted--) {\n"
			+ "			maxindex = 0;\n"
			+ "			for (int index = 1; index < unsorted; index++) {\n"
			+ "				if (a[maxindex] < a[index])\n"
			+ "					maxindex = index;\n"
			+ "			}\n"
			+ "			if (a[maxindex] != a[unsorted - 1])\n"
			+ "				swap(a, maxindex, unsorted - 1);\n"
			+ "		}\n"
			+ "	}\n"
			+ "	private static void swap(int[] a, int pos1, int pos2) {\n"
			+ "		int temp = a[pos1];\n"
			+ "		a[pos1] = a[pos2];\n"
			+ "		a[pos2] = temp;\n"
			+ "	}\n"
			+ "}\n";

	static final double MAX = 5.0;
	static double score = Double.NaN;
	static String report;

	static synchronized double score() throws IOException {
		if (!Double.isNaN(score)) return score;
		Path file = findSource("SelectionSort.java", SOURCE_PATH);
		Unit ref = Unit.parse(REFERENCE, "REFERENCE");
		Unit stu = Unit.parse(new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1), file.toString());
		List<String> orig = new Normalizer(ref, ref.method(1)).run();
		MethodTree m = stu.method(3);
		assertNotNull(m, "selectionSort(int[] a, int l, int r) not found in " + file);
		List<String> mine = new Normalizer(stu, m).run();
		int d0 = SOLUTION_DISTANCE, d = distance(orig, mine);
		score = d <= d0 ? MAX : Math.max(0.0, MAX - (d - d0) / TOKENS_PER_MARK);
		report = String.format("File: %s%n  original : %s%n  student  : %s%n"
				+ "  edit distance from original: student d = %d, lecturer's solution d0 = %d, %.0f tokens per mark%n"
				+ "  SIMILARITY SCORE = %.2f / 5  -> marks = %d%n", file, String.join(" ", orig), String.join(" ", mine),
				d, d0, TOKENS_PER_MARK, score, (int) Math.floor(score + 1e-9));
		System.out.println(report);
		return score;
	}

	private void atLeast(int k) throws IOException {
		double s = score();
		assertTrue(s >= k - 1e-9, String.format("similarity %.2f < %d%n%s", s, k, report));
	}

	@Test void similarityAtLeast1() throws IOException { atLeast(1); }
	@Test void similarityAtLeast2() throws IOException { atLeast(2); }
	@Test void similarityAtLeast3() throws IOException { atLeast(3); }
	@Test void similarityAtLeast4() throws IOException { atLeast(4); }
	@Test void similarityAtLeast5() throws IOException { atLeast(5); }

	// ------------------------------------------------------------------ normalization

	/** Turns a method body into normalized tokens (see the class comment). */
	static final class Normalizer {
		final Unit u; final MethodTree self;
		final List<String> out = new ArrayList<>();
		final Set<String> locals = new HashSet<>();
		final Deque<MethodTree> inlining = new ArrayDeque<>();
		Map<String, List<String>> subst = new HashMap<>();  // helper parameter -> argument tokens
		List<String> result = null;                          // value of the helper being inlined

		Normalizer(Unit u, MethodTree self) { this.u = u; this.self = self; }

		List<String> run() {
			inlining.push(self);
			stmt(self.getBody());
			// rename local variables v1, v2, ... in order of first use (not after '.')
			Map<String, String> ren = new HashMap<>();
			List<String> res = new ArrayList<>();
			for (int i = 0; i < out.size(); i++) {
				String t = out.get(i);
				boolean member = i > 0 && out.get(i - 1).equals(".");
				if (!member && locals.contains(t)) t = ren.computeIfAbsent(t, k -> "v" + (ren.size() + 1));
				res.add(t);
			}
			return res;
		}

		void stmt(StatementTree s) {
			if (s == null) return;
			switch (s.getKind()) {
			case BLOCK:
				for (StatementTree x : ((BlockTree) s).getStatements()) stmt(x);
				return;
			case VARIABLE: {
				VariableTree v = (VariableTree) s;
				locals.add(v.getName().toString());
				if (v.getInitializer() != null && storeResult(v.getName().toString(), v.getInitializer())) return;
				List<String> init = v.getInitializer() == null ? null : expr(v.getInitializer());
				out.addAll(tokens(v.getType().toString()));
				out.add(v.getName().toString());
				if (init != null) { out.add("="); out.addAll(init); }
				return;
			}
			case EXPRESSION_STATEMENT: {
				ExpressionTree e = ((ExpressionStatementTree) s).getExpression();
				if (e instanceof AssignmentTree && ((AssignmentTree) e).getVariable() instanceof IdentifierTree
						&& storeResult(((AssignmentTree) e).getVariable().toString(), ((AssignmentTree) e).getExpression())) return;
				List<String> t = expr(e);
				if (!(helper(e) != null)) out.addAll(t);  // a lone helper call leaves only its inlined code
				return;
			}
			case IF: {
				IfTree t = (IfTree) s;
				List<String> c = expr(strip(t.getCondition()));
				out.add("if"); out.addAll(c);
				stmt(t.getThenStatement());
				if (t.getElseStatement() != null) { out.add("else"); stmt(t.getElseStatement()); }
				out.add("endif");
				return;
			}
			case FOR_LOOP: {
				ForLoopTree t = (ForLoopTree) s;
				for (StatementTree x : t.getInitializer()) stmt(x);
				loop(t.getCondition(), t.getStatement(), t.getUpdate());
				return;
			}
			case WHILE_LOOP: {
				WhileLoopTree t = (WhileLoopTree) s;
				loop(t.getCondition(), t.getStatement(), List.of());
				return;
			}
			case DO_WHILE_LOOP: {
				DoWhileLoopTree t = (DoWhileLoopTree) s;
				loop(t.getCondition(), t.getStatement(), List.of());
				return;
			}
			case ENHANCED_FOR_LOOP: {
				EnhancedForLoopTree t = (EnhancedForLoopTree) s;
				locals.add(t.getVariable().getName().toString());
				List<String> c = expr(t.getExpression());
				out.add("loop"); out.add(t.getVariable().getName().toString()); out.add(":"); out.addAll(c);
				stmt(t.getStatement());
				out.add("endloop");
				return;
			}
			case RETURN: {
				ExpressionTree e = ((ReturnTree) s).getExpression();
				if (inlining.size() > 1) { if (e != null) result = expr(e); return; }  // helper's return value
				List<String> t = e == null ? List.of() : expr(e);
				out.add("return"); out.addAll(t);
				return;
			}
			default:
				out.addAll(substitute(tokens(s.toString())));
			}
		}

		/**
		 * x = helper(...) where the helper returns one of its local variables: inline the helper and
		 * let that variable be x, so "int m = findMax(a, l, r)" costs the same as writing the loop here.
		 */
		boolean storeResult(String x, ExpressionTree init) {
			if (helper(init) == null) return false;
			int start = out.size();
			List<String> value = expr(init);
			if (value.size() != 1 || !locals.contains(value.get(0))) {
				out.addAll(tokens(x)); out.add("="); out.addAll(value);
				return true;
			}
			String y = value.get(0);
			for (int i = start; i < out.size(); i++)
				if (out.get(i).equals(y) && (i == 0 || !out.get(i - 1).equals("."))) out.set(i, x);
			return true;
		}

		void loop(ExpressionTree cond, StatementTree body, List<? extends ExpressionStatementTree> update) {
			List<String> c = cond == null ? List.of("true") : expr(strip(cond));
			out.add("loop"); out.addAll(c);
			stmt(body);
			for (ExpressionStatementTree x : update) stmt(x);
			out.add("endloop");
		}

		/** Tokens of an expression; calls to helper methods are inlined (their code goes to out first). */
		List<String> expr(ExpressionTree e) {
			List<String> toks = substitute(tokens(e.toString()));
			// x > y  ->  y < x   and   x >= y  ->  y <= x   (outermost first)
			List<BinaryTree> greater = new ArrayList<>();
			new TreeScanner<Void, Void>() {
				@Override public Void visitBinary(BinaryTree t, Void v) {
					if (t.getKind() == Tree.Kind.GREATER_THAN || t.getKind() == Tree.Kind.GREATER_THAN_EQUAL) greater.add(t);
					return super.visitBinary(t, v);
				}
			}.scan(e, null);
			for (BinaryTree b : greater) {
				List<String> whole = substitute(tokens(b.toString()));
				int at = Collections.indexOfSubList(toks, whole);
				if (at < 0) continue;
				List<String> flipped = new ArrayList<>(substitute(tokens(b.getRightOperand().toString())));
				flipped.add(b.getKind() == Tree.Kind.GREATER_THAN ? "<" : "<=");
				flipped.addAll(substitute(tokens(b.getLeftOperand().toString())));
				toks.subList(at, at + whole.size()).clear();
				toks.addAll(at, flipped);
			}
			List<MethodInvocationTree> calls = new ArrayList<>();
			new TreeScanner<Void, Void>() {
				@Override public Void visitMethodInvocation(MethodInvocationTree t, Void v) {
					super.visitMethodInvocation(t, v);   // inner calls first
					if (helper(t) != null) calls.add(t);
					return null;
				}
			}.scan(e, null);
			for (MethodInvocationTree c : calls) {
				List<String> callToks = substitute(tokens(c.toString()));
				List<String> value = inline(helper(c), c.getArguments());
				int at = Collections.indexOfSubList(toks, callToks);
				if (at >= 0) {
					toks.subList(at, at + callToks.size()).clear();
					toks.addAll(at, value);
				}
			}
			return toks;
		}

		/** The SelectionSort method a call goes to, if it should be inlined (not recursion). */
		MethodTree helper(ExpressionTree e) {
			if (!(e instanceof MethodInvocationTree)) return null;
			MethodInvocationTree c = (MethodInvocationTree) e;
			ExpressionTree sel = c.getMethodSelect();
			String name;
			if (sel instanceof IdentifierTree) name = ((IdentifierTree) sel).getName().toString();
			else {
				MemberSelectTree ms = (MemberSelectTree) sel;
				String target = ms.getExpression().toString();
				if (!target.equals("this") && !target.equals("SelectionSort")) return null;
				name = ms.getIdentifier().toString();
			}
			MethodTree m = u.method(name, c.getArguments().size());
			if (m == null || m.getBody() == null || inlining.contains(m) || name.equals("selectionSort")) return null;
			return m;
		}

		List<String> inline(MethodTree m, List<? extends ExpressionTree> args) {
			Map<String, List<String>> map = new HashMap<>();
			for (int i = 0; i < args.size(); i++) map.put(m.getParameters().get(i).getName().toString(), expr(args.get(i)));
			Map<String, List<String>> savedSubst = subst; List<String> savedResult = result;
			subst = map; result = null;
			inlining.push(m);
			stmt(m.getBody());
			inlining.pop();
			List<String> value = result == null ? new ArrayList<>() : result;
			subst = savedSubst; result = savedResult;
			return value;
		}

		/** Replaces helper parameter names by the argument tokens (not after '.'). */
		List<String> substitute(List<String> toks) {
			List<String> res = new ArrayList<>();
			for (int i = 0; i < toks.size(); i++) {
				String t = toks.get(i);
				boolean member = i > 0 && toks.get(i - 1).equals(".");
				if (!member && subst.containsKey(t)) res.addAll(subst.get(t)); else res.add(t);
			}
			return res;
		}

		static ExpressionTree strip(ExpressionTree e) {
			while (e instanceof ParenthesizedTree) e = ((ParenthesizedTree) e).getExpression();
			return e;
		}
	}

	// ------------------------------------------------------------------ tokens and distance

	private static final Pattern TOKEN = Pattern.compile(
			"[A-Za-z_$][A-Za-z0-9_$]*|\\d+[lL]?|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'"
			+ "|>>>=|<<=|>>=|>>>|\\+\\+|--|&&|\\|\\||==|!=|<=|>=|\\+=|-=|\\*=|/=|%=|&=|\\|=|\\^=|<<|>>|->|::|\\S");

	/** Java tokens of a piece of code, comments, braces and semicolons removed. */
	static List<String> tokens(String code) {
		String noComments = code.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n\\r]*", " ");
		List<String> out = new ArrayList<>();
		Matcher m = TOKEN.matcher(noComments);
		while (m.find()) if (!m.group().equals("{") && !m.group().equals("}") && !m.group().equals(";")) out.add(m.group());
		return out;
	}

	/** Levenshtein distance between two token lists. */
	static int distance(List<String> x, List<String> y) {
		int[] prev = new int[y.size() + 1], cur = new int[y.size() + 1];
		for (int j = 0; j <= y.size(); j++) prev[j] = j;
		for (int i = 1; i <= x.size(); i++) {
			cur[0] = i;
			for (int j = 1; j <= y.size(); j++)
				cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + (x.get(i - 1).equals(y.get(j - 1)) ? 0 : 1));
			int[] t = prev; prev = cur; cur = t;
		}
		return prev[y.size()];
	}

	// ------------------------------------------------------------------ source loading

	/** A parsed SelectionSort class. */
	static final class Unit {
		ClassTree cls;

		static Unit parse(String source, String name) {
			JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
			assertNotNull(jc, "No Java compiler found: run the tests on a JDK, not a JRE");
			JavaFileObject fo = new SimpleJavaFileObject(URI.create("string:///SelectionSort.java"), JavaFileObject.Kind.SOURCE) {
				@Override public CharSequence getCharContent(boolean ignore) { return source; }
			};
			JavacTask task = (JavacTask) jc.getTask(null, null, d -> { }, List.of("-proc:none"), null, List.of(fo));
			try {
				for (CompilationUnitTree cu : task.parse())
					for (Tree t : cu.getTypeDecls())
						if (t instanceof ClassTree && ((ClassTree) t).getSimpleName().contentEquals("SelectionSort")) {
							Unit u = new Unit(); u.cls = (ClassTree) t; return u;
						}
			} catch (IOException e) { fail(e); }
			fail("class SelectionSort not found in " + name);
			return null;
		}

		MethodTree method(int params) { return method("selectionSort", params); }

		MethodTree method(String name, int params) {
			for (Tree t : cls.getMembers())
				if (t instanceof MethodTree && ((MethodTree) t).getName().contentEquals(name)
						&& ((MethodTree) t).getParameters().size() == params) return (MethodTree) t;
			return null;
		}
	}

	/** Finds the student's file: SOURCE_PATH, then -Dselsort.src, then a search from the project folder. */
	static Path findSource(String fileName, String configured) throws IOException {
		String given = configured != null ? configured : System.getProperty("selsort.src");
		if (given != null) return Paths.get(given).toAbsolutePath();
		Path root = Paths.get(System.getProperty("user.dir"));
		Set<String> skip = Set.of("bin", "out", "build", "target", ".git", ".idea", ".settings", "node_modules");
		List<Path> found;
		try (Stream<Path> s = Files.walk(root, 8)) {
			found = s.filter(f -> f.getFileName().toString().equals(fileName))
					.filter(f -> { for (Path part : root.relativize(f)) if (skip.contains(part.toString())) return false; return true; })
					.collect(Collectors.toList());
		}
		assertFalse(found.isEmpty(), fileName + " not found under " + root + " (set SOURCE_PATH)");
		assertEquals(1, found.size(), "Several " + fileName + " files found, set SOURCE_PATH to the right one: " + found);
		return found.get(0);
	}
}
