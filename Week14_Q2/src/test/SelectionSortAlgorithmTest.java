package test;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

import javax.tools.*;

import org.junit.jupiter.api.Test;

import com.sun.source.tree.*;
import com.sun.source.util.*;

/**
 * Week 14 Lab Q2 - GATE TEST: is selectionSort(int[] a, int l, int r) really a selection sort?
 *
 * If this test FAILS, the student gets 0 for the whole question.
 *
 * How to use: copy this one file next to the student's SelectionSort.java and run it with JUnit 5
 * (same as SelectionSortTest). No extra library is needed: it only uses the Java compiler API that
 * comes with every JDK (javax.tools, com.sun.source). It must run on a JDK, not a bare JRE.
 *
 * The test reads the SOURCE of SelectionSort.java (it does not run the method). It finds the file
 * by searching the project folder; if it picks the wrong file, set SOURCE_PATH below.
 *
 * A method passes when all of these hold (other same-class methods it calls, such as swap or a
 * findMax helper, are checked as if their code were written in place):
 *   1. It uses no library code (Arrays.sort, System.arraycopy, Collections, streams ...);
 *      only System.out printing is allowed.
 *   2. It creates no new array or object (no extra storage).
 *   3. It does not call the given selectionSort(int[] a).
 *   4. It has a scanning loop that compares array elements and remembers a position
 *      (if (a[maxindex] < a[index]) maxindex = index;) and does NOT change the array.
 *   5. The array is changed (swap) only outside that scanning loop, inside a loop around it
 *      (or around a recursive call): one swap per pass.
 *   6. No loop that compares elements also changes the array (that is bubble / insertion /
 *      exchange sort), unless it is the outer loop around a scanning loop.
 * Both "largest to the end" (as given) and "smallest to the front" versions pass.
 * Whether the result is correct is checked by SelectionSortTest, not here.
 */
class SelectionSortAlgorithmTest {

	/** Leave null to search automatically; otherwise e.g. "src/SelectionSort.java". */
	static final String SOURCE_PATH = null;

	@Test
	void isSelectionSort() throws IOException {
		Parsed p = Parsed.load(findSource("SelectionSort.java", SOURCE_PATH));
		MethodTree m = p.method("selectionSort", 3);
		assertNotNull(m, "selectionSort(int[] a, int l, int r) not found in " + p.file);
		assertNotNull(m.getBody(), "selectionSort(int[] a, int l, int r) has no body");

		Analyzer an = new Analyzer(p, m);
		an.scan(m.getBody(), null);
		List<String> problems = an.verdict();

		String report = "File: " + p.file + "\n" + an.summary()
				+ (problems.isEmpty() ? "VERDICT: selection sort\n"
						: "VERDICT: NOT a selection sort -> 0 marks\n  - " + String.join("\n  - ", problems) + "\n");
		System.out.println(report);
		assertTrue(problems.isEmpty(), report);
	}

	// ------------------------------------------------------------------ analysis

	static final class Loop {
		final Tree node; final Loop parent; final long line;
		boolean compares, remembersPos, writes;
		Loop(Tree node, Loop parent, long line) { this.node = node; this.parent = parent; this.line = line; }
		boolean isInside(Loop other) { for (Loop l = this; l != null; l = l.parent) if (l == other) return true; return false; }
		String kind() { return node.getKind().toString().toLowerCase().replace("_loop", "").replace("enhanced_for", "for-each"); }
	}

	static final class Write {
		final Loop innermost; final String where;
		Write(Loop innermost, String where) { this.innermost = innermost; this.where = where; }
	}

	static final class Analyzer extends TreeScanner<Void, Void> {
		final Parsed p; final MethodTree self;
		final List<Loop> loops = new ArrayList<>();
		final List<Write> writes = new ArrayList<>();
		final List<String> problems = new ArrayList<>();
		final Deque<MethodTree> inlining = new ArrayDeque<>();
		Loop current = null;      // innermost loop around the code being scanned
		int insideCompareIf = 0;  // > 0 while inside an if whose condition compares array elements
		boolean recursive = false;

		Analyzer(Parsed p, MethodTree self) { this.p = p; this.self = self; inlining.push(self); }

		private Void loop(Tree t) {
			Loop l = new Loop(t, current, p.line(t));
			loops.add(l);
			Loop saved = current; current = l;
			int savedIf = insideCompareIf; insideCompareIf = 0;
			super.scan(t, null);
			current = saved; insideCompareIf = savedIf;
			return null;
		}

		// TreeScanner calls these with the loop node; scan the children through super.visitXxx
		@Override public Void scan(Tree t, Void v) {
			if (t == null) return null;
			switch (t.getKind()) {
			case FOR_LOOP: case ENHANCED_FOR_LOOP: case WHILE_LOOP: case DO_WHILE_LOOP:
				if (current == null || current.node != t) return loop(t);
			default:
				return super.scan(t, v);
			}
		}

		@Override public Void visitIf(IfTree t, Void v) {
			scan(t.getCondition(), v);
			boolean cmp = comparesArray(t.getCondition());
			if (cmp) insideCompareIf++;
			scan(t.getThenStatement(), v);
			scan(t.getElseStatement(), v);
			if (cmp) insideCompareIf--;
			return null;
		}

		@Override public Void visitBinary(BinaryTree t, Void v) {
			if (isRelational(t) && (hasArrayAccess(t.getLeftOperand()) || hasArrayAccess(t.getRightOperand())) && current != null)
				current.compares = true;
			return super.visitBinary(t, v);
		}

		@Override public Void visitAssignment(AssignmentTree t, Void v) {
			assigned(t.getVariable(), t.getExpression(), t);
			return super.visitAssignment(t, v);
		}

		@Override public Void visitCompoundAssignment(CompoundAssignmentTree t, Void v) {
			assigned(t.getVariable(), null, t);
			return super.visitCompoundAssignment(t, v);
		}

		@Override public Void visitUnary(UnaryTree t, Void v) {
			switch (t.getKind()) {
			case PREFIX_INCREMENT: case PREFIX_DECREMENT: case POSTFIX_INCREMENT: case POSTFIX_DECREMENT:
				if (t.getExpression() instanceof ArrayAccessTree) write(t);
			default:
			}
			return super.visitUnary(t, v);
		}

		@Override public Void visitVariable(VariableTree t, Void v) {
			// int m = (a[i] > a[m]) ? i : m;  counts as remembering a position
			if (t.getInitializer() != null && current != null && t.getInitializer() instanceof ConditionalExpressionTree
					&& comparesArray(((ConditionalExpressionTree) t.getInitializer()).getCondition()))
				current.remembersPos = true;
			return super.visitVariable(t, v);
		}

		private void assigned(ExpressionTree var, ExpressionTree rhs, Tree t) {
			if (strip(var) instanceof ArrayAccessTree) { write(t); return; }
			if (current == null) return;
			if (insideCompareIf > 0) current.remembersPos = true;
			if (rhs instanceof ConditionalExpressionTree && comparesArray(((ConditionalExpressionTree) rhs).getCondition()))
				current.remembersPos = true;
		}

		private void write(Tree t) {
			MethodTree in = inlining.peek();
			writes.add(new Write(current, p.line(t) + (in == self ? "" : " (in " + in.getName() + ")")));
			for (Loop l = current; l != null; l = l.parent) l.writes = true;
		}

		@Override public Void visitNewArray(NewArrayTree t, Void v) {
			problems.add("line " + p.line(t) + ": creates a new array (" + t + ")");
			return super.visitNewArray(t, v);
		}

		@Override public Void visitNewClass(NewClassTree t, Void v) {
			problems.add("line " + p.line(t) + ": creates a new object (" + t.getIdentifier() + ")");
			return super.visitNewClass(t, v);
		}

		@Override public Void visitLambdaExpression(LambdaExpressionTree t, Void v) {
			problems.add("line " + p.line(t) + ": uses a lambda expression");
			return null;
		}

		@Override public Void visitMemberReference(MemberReferenceTree t, Void v) {
			problems.add("line " + p.line(t) + ": uses a method reference (" + t + ")");
			return null;
		}

		@Override public Void visitMethodInvocation(MethodInvocationTree t, Void v) {
			for (ExpressionTree a : t.getArguments()) scan(a, v);
			ExpressionTree sel = t.getMethodSelect();
			String name;
			if (sel instanceof IdentifierTree) {
				name = ((IdentifierTree) sel).getName().toString();
			} else {
				MemberSelectTree ms = (MemberSelectTree) sel;
				String target = ms.getExpression().toString();
				name = ms.getIdentifier().toString();
				if (target.equals("System.out") || target.equals("System.err")) return null;  // printing is fine
				if (!target.equals("this") && !target.equals(p.className)) {
					problems.add("line " + p.line(t) + ": calls library/other code " + sel + "(...)");
					scan(ms.getExpression(), v);
					return null;
				}
			}
			int n = t.getArguments().size();
			if (name.equals("selectionSort") && n == 1) {
				problems.add("line " + p.line(t) + ": calls the given selectionSort(int[] a) instead of writing the range version");
				return null;
			}
			MethodTree callee = p.method(name, n);
			if (callee == null) {
				problems.add("line " + p.line(t) + ": calls " + name + "(...), which is not in " + p.className);
				return null;
			}
			if (callee == self) { recursive = true; return null; }
			if (inlining.contains(callee) || callee.getBody() == null) return null;  // other recursion: ignore
			inlining.push(callee);
			int savedIf = insideCompareIf; insideCompareIf = 0;
			scan(callee.getBody(), v);  // treat the helper's code as written here
			insideCompareIf = savedIf;
			inlining.pop();
			return null;
		}

		List<String> verdict() {
			List<String> out = new ArrayList<>(problems);
			List<Loop> scanLoops = loops.stream().filter(l -> l.compares && l.remembersPos && !l.writes).collect(Collectors.toList());
			for (Loop l : loops)  // an outer loop may compare + swap (if (a[m] > a[r]) swap), if a scan loop is inside it
				if (l.compares && l.writes && scanLoops.stream().noneMatch(s -> s != l && s.isInside(l)))
					out.add("line " + l.line + ": this " + l.kind() + " loop compares elements AND changes the array"
							+ " (bubble / insertion / exchange sort style)");
			if (scanLoops.isEmpty()) {
				out.add("no scanning loop that only looks for the largest/smallest element"
						+ " (compare a[..], remember its position, do not change the array)");
				return out;
			}
			boolean swapOutside = false;
			for (Loop s : scanLoops)
				for (Write w : writes) {
					boolean outsideScan = w.innermost == null || !w.innermost.isInside(s);
					boolean aroundScan = w.innermost == null ? recursive : (s.isInside(w.innermost) && w.innermost != s);
					if (outsideScan && aroundScan) swapOutside = true;
				}
			if (!swapOutside)
				out.add("the array is never changed once per pass of a loop (or recursive call) around the scanning loop");
			return out;
		}

		String summary() {
			StringBuilder sb = new StringBuilder();
			for (Loop l : loops)
				sb.append(String.format("  %-8s loop line %-4d compares=%-5b remembersPosition=%-5b changesArray=%b%n",
						l.kind(), l.line, l.compares, l.remembersPos, l.writes));
			sb.append("  array writes at lines: ")
					.append(writes.stream().map(w -> w.where).distinct().collect(Collectors.joining(", ")))
					.append(recursive ? "   (recursive)" : "").append('\n');
			return sb.toString();
		}

		static boolean isRelational(BinaryTree t) {
			switch (t.getKind()) {
			case LESS_THAN: case GREATER_THAN: case LESS_THAN_EQUAL: case GREATER_THAN_EQUAL: return true;
			default: return false;
			}
		}

		static boolean hasArrayAccess(Tree t) {
			Boolean r = new TreeScanner<Boolean, Void>() {
				@Override public Boolean visitArrayAccess(ArrayAccessTree a, Void v) { return true; }
				@Override public Boolean reduce(Boolean a, Boolean b) { return Boolean.TRUE.equals(a) || Boolean.TRUE.equals(b); }
			}.scan(t, null);
			return Boolean.TRUE.equals(r);
		}

		static boolean comparesArray(Tree t) {
			Boolean r = new TreeScanner<Boolean, Void>() {
				@Override public Boolean visitBinary(BinaryTree b, Void v) {
					if (isRelational(b) && (hasArrayAccess(b.getLeftOperand()) || hasArrayAccess(b.getRightOperand()))) return true;
					return super.visitBinary(b, v);
				}
				@Override public Boolean reduce(Boolean a, Boolean b) { return Boolean.TRUE.equals(a) || Boolean.TRUE.equals(b); }
			}.scan(t, null);
			return Boolean.TRUE.equals(r);
		}

		static ExpressionTree strip(ExpressionTree e) {
			while (e instanceof ParenthesizedTree) e = ((ParenthesizedTree) e).getExpression();
			return e;
		}
	}

	// ------------------------------------------------------------------ source loading (shared)

	static final class Parsed {
		Path file; CompilationUnitTree cu; ClassTree cls; String className; SourcePositions pos; String text;

		static Parsed load(Path file) throws IOException {
			JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
			assertNotNull(jc, "No Java compiler found: run the tests on a JDK, not a JRE");
			StandardJavaFileManager fm = jc.getStandardFileManager(null, null, StandardCharsets.ISO_8859_1);
			JavacTask task = (JavacTask) jc.getTask(null, fm, d -> { }, List.of("-proc:none", "-encoding", "ISO-8859-1"),
					null, fm.getJavaFileObjects(file.toFile()));
			Parsed p = new Parsed();
			p.file = file;
			p.cu = task.parse().iterator().next();
			p.pos = Trees.instance(task).getSourcePositions();
			p.text = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
			for (Tree t : p.cu.getTypeDecls())
				if (t instanceof ClassTree && ((ClassTree) t).getSimpleName().contentEquals("SelectionSort")) p.cls = (ClassTree) t;
			assertNotNull(p.cls, "class SelectionSort not found in " + file);
			p.className = p.cls.getSimpleName().toString();
			return p;
		}

		MethodTree method(String name, int params) {
			for (Tree t : cls.getMembers())
				if (t instanceof MethodTree && ((MethodTree) t).getName().contentEquals(name)
						&& ((MethodTree) t).getParameters().size() == params) return (MethodTree) t;
			return null;
		}

		long line(Tree t) { return cu.getLineMap().getLineNumber(pos.getStartPosition(cu, t)); }

		String source(Tree t) { return text.substring((int) pos.getStartPosition(cu, t), (int) pos.getEndPosition(cu, t)); }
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
