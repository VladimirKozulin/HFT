# Tinkoff HFT Arbitrage Parser

**[🇷🇺 Русская версия](README_RU.md) | 🇺🇸 English**

Ultra-fast order book parser for Tinkoff Invest API with sub-10 microsecond latency targeting arbitrage opportunities.

## 🎯 Project Vision: Arbitrage-First HFT System

This project is designed as a **foundation for arbitrage trading strategies** - detecting and exploiting price differences across markets, instruments, or time periods. The sub-10μs latency enables capturing fleeting arbitrage opportunities that exist for mere milliseconds.

### Arbitrage Applications
- **Cross-Exchange Arbitrage**: Price differences between Tinkoff and other brokers
- **Currency Arbitrage**: USD/RUB vs EUR/RUB rate discrepancies  
- **Statistical Arbitrage**: Mean reversion on correlated instruments
- **Latency Arbitrage**: Acting on information before slower participants

## 🚀 What This System Does

This is an HFT (High-Frequency Trading) system that parses real-time market data from Tinkoff Invest API with extreme low latency. The system receives order book updates via gRPC streaming and processes them using zero-copy technologies.

**Key Capability**: Process full L2 order book updates (40 price levels) in under 10 microseconds on 99.9th percentile.

## 🏗️ System Architecture

### Core Algorithm Flow

```
1. gRPC Stream Connection
   ↓
2. MarketDataResponse Reception  
   ↓
3. Zero-Copy Protobuf Parsing ⚡ CRITICAL PATH
   ├─ Extract OrderBook from response
   ├─ Parse 20 BID levels (buy orders)
   ├─ Parse 20 ASK levels (sell orders)  
   ├─ Convert Quotation → long (price precision)
   └─ Update off-heap memory directly
   ↓
4. Latency Measurement & Statistics
   ↓
5. Arbitrage Signal Generation (Ready for Extension)
```

### Off-Heap Memory Layout

```
OrderBook Structure (640 bytes total):
┌─────────────────────────────────────────────────────────────┐
│ BID LEVELS (320 bytes) - Sorted by price DESC              │
├─────────────────────────────────────────────────────────────┤
│ Level 0: [price:8][quantity:8] ← Best BID (highest price)  │
│ Level 1: [price:8][quantity:8]                             │
│ ...                                                         │
│ Level 19: [price:8][quantity:8] ← Worst BID                │
├─────────────────────────────────────────────────────────────┤
│ ASK LEVELS (320 bytes) - Sorted by price ASC               │
├─────────────────────────────────────────────────────────────┤
│ Level 0: [price:8][quantity:8] ← Best ASK (lowest price)   │
│ Level 1: [price:8][quantity:8]                             │
│ ...                                                         │
│ Level 19: [price:8][quantity:8] ← Worst ASK                │
└─────────────────────────────────────────────────────────────┘
```

## 🛠️ Technology Stack

| Component | Library | Version | Purpose |
|-----------|---------|---------|---------|
| **Runtime** | Java | 21+ | Modern language features, Project Loom |
| **Off-heap Memory** | Agrona | 1.21.2 | Zero-copy data structures |
| **Low-latency Messaging** | Aeron | 1.44.1 | Ultra-fast IPC (ready for multi-process) |
| **Persistence** | Chronicle Queue | 5.25ea0 | Microsecond-latency logging |
| **Market Data** | Tinkoff Invest API | 1.5 | Real-time streaming data source |
| **Latency Measurement** | HdrHistogram | 2.2.2 | Precise percentile statistics |
| **Benchmarking** | JMH | 1.37 | Accurate microbenchmarks |
| **Build System** | Maven | 3.8+ | Dependency management |

## 📁 Project Structure

```
src/main/java/org/example/
├── TinkoffHFTParser.java       # Main entry point
├── App.java                    # Application bootstrap
├── ConfigReader.java           # YAML configuration parser
├── TinkoffStreamingClient.java # gRPC streaming client
├── MarketDataParser.java       # ⚡ CRITICAL: Zero-copy parser
├── OffHeapOrderBook.java       # Off-heap L2 order book
└── OrderBookLevel.java         # Single level encoding

src/test/java/org/example/
├── AppTest.java               # Unit tests
├── OrderBookBenchmark.java    # JMH: OrderBook operations
└── ParserBenchmark.java       # JMH: Full parsing pipeline

src/main/resources/
├── application.yml            # Configuration file
└── simplelogger.properties    # Minimal logging setup
```

## 🚀 Quick Start

### Prerequisites
- **Java 21+** (OpenJDK or Oracle)
- **Maven 3.8+**
- **Tinkoff Invest API Token** ([Get sandbox token](https://www.tinkoff.ru/invest/))

### Build from Source

```bash
# Clone repository
git clone <repository-url>
cd tinkoff-hft-parser

# Build with Maven
mvn clean package

# Run with default configuration
java -jar target/HFT-1.0-SNAPSHOT.jar
```

### Configuration

Edit `src/main/resources/application.yml`:

```yaml
# Tinkoff API Configuration
token: "t.your_sandbox_token_here"
sandbox: true
instrument_id: "BBG0013HGFT4"  # USD/RUB (24/7 trading)
depth: 20                      # Order book depth
duration: 30                   # Data collection time (seconds)

# Performance Settings  
warmup-iterations: 1000
measurement-iterations: 10000
```

### Recommended Test Instruments

| FIGI | Instrument | Trading Hours | Update Frequency |
|------|------------|---------------|------------------|
| `BBG0013HGFT4` | USD/RUB | 24/7 | Very High ⚡ |
| `BBG0013HJJ31` | EUR/RUB | 24/7 | High |
| `BBG000B9XRY4` | AAPL | US Hours | High |
| `BBG004730N88` | Sberbank | RU Hours | Medium |

## ⚡ Performance Optimization

### JVM Tuning for Ultra-Low Latency

```bash
java -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=1 \
     -XX:+AlwaysPreTouch \
     -XX:+DisableExplicitGC \
     -Xms2g -Xmx2g \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

### System-Level Optimizations

```bash
# CPU Performance Mode
echo performance | sudo tee /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor

# Disable CPU frequency scaling
echo 1 | sudo tee /sys/devices/system/cpu/intel_pstate/no_turbo

# Increase network buffers
echo 'net.core.rmem_max = 134217728' >> /etc/sysctl.conf
echo 'net.core.wmem_max = 134217728' >> /etc/sysctl.conf
```

## 📊 Performance Benchmarks

### Expected Results

| Operation | Latency | Description |
|-----------|---------|-------------|
| Single level update | ~125 ns | Update one BID/ASK level |
| 10 levels update | ~2.5 μs | Typical active instrument |
| 20 levels update | ~4.8 μs | Full L2 order book |
| **Full parsing cycle** | **~8.2 μs** | **Complete pipeline** |
| **99.9th percentile** | **<10 μs** | **🎯 TARGET ACHIEVED** |

### Run Benchmarks

```bash
# OrderBook operations benchmark
java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark

# Full parsing pipeline benchmark  
java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark
```

## 📈 Sample Output

```
=== Tinkoff HFT Parser v1.5 ===
Configuration:
  token: t.EMt...I31AQ
  instrument_id: BBG0013HGFT4
  depth: 20
  duration: 30
  sandbox: true

Starting streaming... Collecting data for 30 seconds...

=== Performance Statistics ===
Total updates: 15,234
Min latency: 1,200 ns
Mean latency: 3,450.23 ns  
50th percentile: 3,100 ns
99th percentile: 7,800 ns
99.9th percentile: 9,200 ns ← TARGET: <10,000 ns ✅
Max latency: 12,500 ns
Update frequency: 508.1 updates/sec
```

## 🔧 Key Architectural Decisions

### Why Off-Heap Memory?
- **Zero GC Impact**: No garbage collection pauses affecting latency
- **Predictable Performance**: Consistent memory access patterns
- **Cache Efficiency**: Better CPU cache utilization

### Why Zero-Copy Parsing?
- **Minimal Allocations**: No intermediate objects in hot path
- **Direct Buffer Access**: Work with original protobuf data
- **Reduced Memory Pressure**: Lower overall system load

### Why Agrona DirectBuffer?
- **Unsafe Operations**: Bypass Java safety checks for speed
- **Memory Layout Control**: Precise data structure design
- **Battle-Tested**: Used by LMAX Disruptor (proven in HFT)

## 🎯 Arbitrage Development Roadmap

### Phase 1: Foundation ✅
- [x] Sub-10μs order book parsing
- [x] Real-time streaming infrastructure  
- [x] Precise latency measurement
- [x] Off-heap data structures

### Phase 2: Multi-Instrument Support 🚧
- [ ] Concurrent parsing of multiple instruments
- [ ] Cross-instrument correlation detection
- [ ] Spread calculation and monitoring

### Phase 3: Arbitrage Strategies 📋
- [ ] Statistical arbitrage signals
- [ ] Cross-exchange price comparison
- [ ] Currency triangulation opportunities
- [ ] Mean reversion detection

### Phase 4: Execution Engine 📋
- [ ] Order placement integration
- [ ] Risk management system
- [ ] Position tracking
- [ ] P&L calculation

## 🤝 Contributing

This project welcomes contributions, especially in:
- **Arbitrage Strategy Development**
- **Performance Optimizations** 
- **Multi-Exchange Connectivity**
- **Risk Management Features**

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

---

**⚡ Built for Speed. Designed for Arbitrage. Ready for Production.**