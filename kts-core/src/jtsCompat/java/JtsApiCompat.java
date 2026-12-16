import java.io.File;
import java.io.ObjectStreamClass;
import java.io.ObjectStreamField;
import java.io.Serializable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

/**
 * Compares the API of jts-core with that of KTS, as the JVM links it: for every public or protected class, method,
 * constructor and field of jts-core, the class of the same simple name in the KTS package must exist with the same
 * kind (interface, enum, ...), the same supertypes, and members with the same erased signature, the same static-ness
 * and at least the same visibility. For every Serializable class it also compares the serialized form: the
 * serialVersionUID and the serializable fields, which old documents written with JTS depend on.
 * <p>
 * Each difference is a line: {@code MISSING-CLASS}, {@code KIND}, {@code SUPER}, {@code MISSING-METHOD},
 * {@code MISSING-CONSTRUCTOR}, {@code MISSING-FIELD}, {@code RETURN}, {@code TYPE}, {@code STATIC},
 * {@code VISIBILITY}, {@code FINAL} (a class or method that JTS lets
 * subclasses extend or override), {@code SERIAL-UID}, {@code SERIAL-FIELDS}.
 * <p>
 * Usage: {@code JtsApiCompat <jts-core.jar> <ktsPackage> <resultsFile>}, with KTS on the classpath.
 */
public class JtsApiCompat {
  private static final String JTS = "org.locationtech.jts";
  private static String kts;

  public static void main(String[] args) throws Exception {
    File jar = new File(args[0]);
    kts = args[1];
    TreeSet<String> results = new TreeSet<>();
    int classes = 0;
    try (URLClassLoader jtsLoader = new URLClassLoader(new URL[]{jar.toURI().toURL()}, ClassLoader.getPlatformClassLoader());
         JarFile jarFile = new JarFile(jar)) {
      ClassLoader ktsLoader = JtsApiCompat.class.getClassLoader();
      List<String> names = new ArrayList<>();
      for (JarEntry e : jarFile.stream().collect(Collectors.toList())) {
        String n = e.getName();
        if (n.endsWith(".class") && !n.contains("module-info") && !n.contains("package-info")) {
          names.add(n.substring(0, n.length() - 6).replace('/', '.'));
        }
      }
      names.sort(null);
      for (String name : names) {
        Class<?> j = Class.forName(name, false, jtsLoader);
        if (!isApi(j)) continue;
        classes++;
        Class<?> k;
        try {
          k = Class.forName(map(name), false, ktsLoader);
        } catch (ClassNotFoundException | LinkageError e) {
          results.add("MISSING-CLASS\t" + name);
          continue;
        }
        compareClass(j, k, ktsLoader, results);
      }
    }
    List<String> lines = new ArrayList<>(results);
    Files.write(new File(args[2]).toPath(), lines);
    System.out.println(classes + " classes of jts-core compared, " + lines.size() + " differences");
  }

  private static boolean isApi(Class<?> c) {
    if (c.isSynthetic() || c.isAnonymousClass() || c.isLocalClass()) return false;
    for (Class<?> o = c; o != null; o = o.getDeclaringClass()) {
      int m = o.getModifiers();
      if (!Modifier.isPublic(m) && !Modifier.isProtected(m)) return false;
    }
    return true;
  }

  private static String map(String name) {
    if (name.equals(JTS)) return kts;
    return name.replace(JTS + ".", kts + ".");
  }

  private static String typeName(Class<?> c) {
    return c.getName();
  }

  private static void compareClass(Class<?> j, Class<?> k, ClassLoader ktsLoader, TreeSet<String> results) {
    String name = j.getName();
    if (j.isInterface() != k.isInterface() || j.isEnum() != k.isEnum() || j.isAnnotation() != k.isAnnotation()) {
      results.add("KIND\t" + name + "\t" + kind(j) + "\t" + kind(k));
    }
    if (Modifier.isStatic(j.getModifiers()) != Modifier.isStatic(k.getModifiers()) && j.getDeclaringClass() != null) {
      results.add("STATIC\t" + name);
    }
    // A class or method that JTS lets subclasses extend or override (Kotlin's are final unless open)
    boolean extensible = !Modifier.isFinal(j.getModifiers()) && !j.isInterface() && !j.isEnum() && hasApiConstructor(j);
    boolean ktsFinal = Modifier.isFinal(k.getModifiers());
    if (extensible && ktsFinal) {
      results.add("FINAL\t" + name);
    }
    List<Class<?>> supers = new ArrayList<>();
    if (j.getSuperclass() != null) supers.add(j.getSuperclass());
    supers.addAll(Arrays.asList(j.getInterfaces()));
    for (Class<?> s : supers) {
      try {
        Class<?> ks = Class.forName(map(s.getName()), false, ktsLoader);
        if (!ks.isAssignableFrom(k)) results.add("SUPER\t" + name + "\t" + s.getName());
      } catch (ClassNotFoundException | LinkageError e) {
        results.add("SUPER\t" + name + "\t" + s.getName());
      }
    }

    for (Constructor<?> c : j.getDeclaredConstructors()) {
      if (!isApi(c) || c.isSynthetic()) continue;
      String params = params(c.getParameterTypes());
      Constructor<?> match = null;
      for (Constructor<?> kc : k.getDeclaredConstructors()) {
        if (params(kc.getParameterTypes()).equals(params)) match = kc;
      }
      String id = name + "#<init>(" + params + ")";
      if (match == null) results.add("MISSING-CONSTRUCTOR\t" + id);
      else checkVisibility(c, match, id, results);
    }

    for (Method m : j.getDeclaredMethods()) {
      if (!isApi(m) || m.isSynthetic() || m.isBridge()) continue;
      String params = params(m.getParameterTypes());
      String id = name + "#" + m.getName() + "(" + params + ")";
      Method match = findMethod(k, m.getName(), params, map(typeName(m.getReturnType())));
      if (match == null) {
        results.add("MISSING-METHOD\t" + id);
        continue;
      }
      if (!typeName(match.getReturnType()).equals(map(typeName(m.getReturnType())))) {
        results.add("RETURN\t" + id + "\t" + typeName(m.getReturnType()) + "\t" + typeName(match.getReturnType()));
      }
      if (Modifier.isStatic(m.getModifiers()) != Modifier.isStatic(match.getModifiers())) {
        results.add("STATIC\t" + id);
      }
      if (extensible && !ktsFinal && !Modifier.isStatic(m.getModifiers()) && !Modifier.isFinal(m.getModifiers())
          && Modifier.isFinal(match.getModifiers())) {
        results.add("FINAL\t" + id);
      }
      checkVisibility(m, match, id, results);
    }

    for (Field f : j.getDeclaredFields()) {
      if (!isApi(f) || f.isSynthetic()) continue;
      String id = name + "#" + f.getName();
      Field match = findField(k, f.getName());
      if (match == null) {
        results.add("MISSING-FIELD\t" + id);
        continue;
      }
      if (!typeName(match.getType()).equals(map(typeName(f.getType())))) {
        results.add("TYPE\t" + id + "\t" + typeName(f.getType()) + "\t" + typeName(match.getType()));
      }
      if (Modifier.isStatic(f.getModifiers()) != Modifier.isStatic(match.getModifiers())) {
        results.add("STATIC\t" + id);
      }
      checkVisibility(f, match, id, results);
    }

    if (Serializable.class.isAssignableFrom(j) && !j.isInterface() && !j.isEnum()) {
      compareSerialization(j, k, results);
    }
  }

  private static void compareSerialization(Class<?> j, Class<?> k, TreeSet<String> results) {
    String name = j.getName();
    ObjectStreamClass js;
    ObjectStreamClass ks;
    try {
      js = ObjectStreamClass.lookup(j);
      ks = ObjectStreamClass.lookup(k);
    } catch (Throwable t) {
      results.add("SERIAL-UID\t" + name + "\t" + t.getClass().getName());
      return;
    }
    if (ks == null) {
      results.add("SERIAL-UID\t" + name + "\tnot serializable");
      return;
    }
    if (js.getSerialVersionUID() != ks.getSerialVersionUID()) {
      results.add("SERIAL-UID\t" + name + "\t" + js.getSerialVersionUID() + "\t" + ks.getSerialVersionUID());
    }
    String jf = fields(js);
    String kf = fields(ks);
    if (!jf.equals(kf)) {
      results.add("SERIAL-FIELDS\t" + name + "\t" + jf + "\t" + kf);
    }
  }

  private static String fields(ObjectStreamClass c) {
    StringBuilder sb = new StringBuilder();
    for (ObjectStreamField f : c.getFields()) {
      if (sb.length() > 0) sb.append(' ');
      sb.append(f.getName()).append(':').append(map(f.getTypeString() == null ? String.valueOf(f.getTypeCode())
          : f.getTypeString().replace('/', '.')).replace('.', '/'));
    }
    return sb.toString();
  }

  private static boolean hasApiConstructor(Class<?> c) {
    for (Constructor<?> constructor : c.getDeclaredConstructors()) {
      if (isApi(constructor)) return true;
    }
    return false;
  }

  private static boolean isApi(Member m) {
    return Modifier.isPublic(m.getModifiers()) || Modifier.isProtected(m.getModifiers());
  }

  private static void checkVisibility(Member j, Member k, String id, TreeSet<String> results) {
    if (Modifier.isPublic(j.getModifiers()) && !Modifier.isPublic(k.getModifiers())
        || Modifier.isProtected(j.getModifiers()) && !Modifier.isPublic(k.getModifiers()) && !Modifier.isProtected(k.getModifiers())) {
      results.add("VISIBILITY\t" + id);
    }
  }

  private static String kind(Class<?> c) {
    return c.isAnnotation() ? "annotation" : c.isInterface() ? "interface" : c.isEnum() ? "enum" : "class";
  }

  private static String params(Class<?>[] types) {
    StringBuilder sb = new StringBuilder();
    for (Class<?> t : types) {
      if (sb.length() > 0) sb.append(',');
      sb.append(map(typeName(t)));
    }
    return sb.toString();
  }

  /**
   * The method as the JVM resolves it: declared in the class, its superclasses, or its interfaces. A class may declare
   * several methods with the name and parameters, differing in their return types (a Kotlin property's getter beside
   * the method of JTS): the one returning {@code returnType} is taken, else the first, so that the result does not
   * depend on the unspecified order of getDeclaredMethods.
   */
  private static Method findMethod(Class<?> c, String name, String params, String returnType) {
    for (Class<?> o = c; o != null; o = o.getSuperclass()) {
      Method first = null;
      for (Method m : o.getDeclaredMethods()) {
        if (m.getName().equals(name) && !m.isBridge() && params(m.getParameterTypes()).equals(params)) {
          if (typeName(m.getReturnType()).equals(returnType)) return m;
          if (first == null || m.toString().compareTo(first.toString()) < 0) first = m;
        }
      }
      if (first != null) return first;
    }
    for (Class<?> i : allInterfaces(c)) {
      for (Method m : i.getDeclaredMethods()) {
        if (m.getName().equals(name) && params(m.getParameterTypes()).equals(params)) return m;
      }
    }
    return null;
  }

  private static Field findField(Class<?> c, String name) {
    for (Class<?> o = c; o != null; o = o.getSuperclass()) {
      for (Field f : o.getDeclaredFields()) {
        if (f.getName().equals(name)) return f;
      }
    }
    for (Class<?> i : allInterfaces(c)) {
      for (Field f : i.getDeclaredFields()) {
        if (f.getName().equals(name)) return f;
      }
    }
    return null;
  }

  private static List<Class<?>> allInterfaces(Class<?> c) {
    List<Class<?>> result = new ArrayList<>();
    for (Class<?> o = c; o != null; o = o.getSuperclass()) {
      for (Class<?> i : o.getInterfaces()) collect(i, result);
    }
    return result;
  }

  private static void collect(Class<?> i, List<Class<?>> result) {
    if (result.contains(i)) return;
    result.add(i);
    for (Class<?> s : i.getInterfaces()) collect(s, result);
  }
}
