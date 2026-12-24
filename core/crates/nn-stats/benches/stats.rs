use criterion::{criterion_group, criterion_main, Criterion};
use nn_stats::{median, summarize_throughput};
use std::hint::black_box;

fn bench_stats(c: &mut Criterion) {
    let samples: Vec<f64> = (0..10_000)
        .map(|i| 1_000.0 + (i % 97) as f64 * 13.7)
        .collect();
    c.bench_function("median_10k", |b| {
        b.iter(|| median(black_box(&samples)));
    });
    let trace: Vec<f64> = (0..1_000)
        .map(|i| 25_000_000.0 + (i % 17) as f64 * 20_000.0)
        .collect();
    c.bench_function("summarize_1k", |b| {
        b.iter(|| summarize_throughput(black_box(&trace)));
    });
}

criterion_group!(benches, bench_stats);
criterion_main!(benches);
