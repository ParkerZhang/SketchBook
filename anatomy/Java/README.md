# Java 21 Interview Preparation

Learning repository for **Java 21 backend developer interview** preparation.

Context: tailored around the **RBC Capital Markets – Prime Brokerage Java Developer** role
(see `../Resume/` for the JD and tailored resume).

## Goal

Be interview-ready with runnable, tested Java 21 code covering language depth, core
Java internals, concurrency, and data structures & algorithms.

## Learning Path

### Phase 1 — Java 21 Language Features (weeks 1–2)
- [x] Records, sealed classes/interfaces, pattern matching (instanceof + switch)
- [x] Switch expressions, text blocks, sequenced collections, string templates
- [x] Virtual threads, `Executors.newVirtualThreadPerTaskExecutor`

### Phase 2 — Core Java Refresh (weeks 2–4)
- [ ] OOP, collections internals (HashMap, ConcurrentHashMap, ArrayList)
- [ ] equals/hashCode contract, generics type erasure, exceptions, I/O

### Phase 3 — Concurrency (weeks 4–6)
- [ ] Threads, ExecutorService, virtual threads, locks, thread-safe design
- [ ] Producer/consumer, BlockingQueue, CompletableFuture

### Phase 4 — Data Structures & Algorithms in Java (weeks 6–9)
- [ ] Arrays, strings, linked lists, hash maps, trees, graphs, sorting/searching

### Phase 5 — Design Patterns & System Design (weeks 9–11)
- [ ] Creational/structural/behavioral patterns, JVM memory/GC, Spring (if required)

### Phase 6 — Mock Interviews & Polish (weeks 11–12)
- [ ] Run samples out loud, explain trade-offs, time-boxed practice

## Interview Code Samples

| Sample | Topic | Location |
|---|---|---|
| ReverseLinkedList | Linked list reversal (iterative + recursive) | `datastructures/linkedlist` |
| TwoSum | Two-sum via HashMap | `datastructures/hashmap` |
| LRUCache | LRU eviction design | `design` |
| ThreadSafeSingleton | Thread-safe creation (holder pattern) | `concurrency` |
| ProducerConsumer | BlockingQueue hand-off | `concurrency` |
| VirtualThreadsDemo | Java 21 virtual threads | `concurrency` |
| StreamGrouping | Stream `groupingBy` | `collections` |
| RecordPatternDemo | Records + pattern matching | `java21` |
| SealedInterfacesDemo | Sealed interfaces + pattern switch | `java21` |
| SwitchExpressions | Switch expressions (enum/constants) | `java21` |
| TextBlocks | Text blocks with placeholders | `java21` |
| SequencedCollections | getFirst/getLast/reversed | `java21` | |

## Test Harness

```bash
export JAVA_HOME=/home/u/.jdks/jdk-21.0.13+9   # Temurin JDK 21
mvn test
```

## Guided learning in VS Code

Install the local MCP tutor dependencies from the sibling `../mcp` directory with
`npm install`, then start the **java-learning-tutor** server from VS Code's MCP controls.
In Copilot Chat, choose the **Java learning session** prompt to study a course
interactively. See [the tutor setup guide](../mcp/README.md) for details.
