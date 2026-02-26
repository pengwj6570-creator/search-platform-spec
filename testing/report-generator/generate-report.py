#!/usr/bin/env python3
# generate-report.py

import json
import os
import sys
from datetime import datetime
from jinja2 import Environment, FileSystemLoader

def load_k6_results(filepath):
    """Load k6 test results"""
    if not os.path.exists(filepath):
        return None

    metrics = {
        'http_req_duration': [],
        'http_reqs': 0,
        'iterations': 0,
    }

    with open(filepath) as f:
        for line in f:
            try:
                data = json.loads(line)
                if data['type'] == 'Point':
                    metric = data['metric']
                    if metric in metrics:
                        metrics[metric].append(data['data']['value'])
            except:
                pass

    return {
        'avg_latency': sum(metrics['http_req_duration']) / len(metrics['http_req_duration']) if metrics['http_req_duration'] else 0,
        'max_latency': max(metrics['http_req_duration']) if metrics['http_req_duration'] else 0,
        'min_latency': min(metrics['http_req_duration']) if metrics['http_req_duration'] else 0,
        'total_requests': metrics['http_reqs'],
    }

def generate_report(results_dir, output_file):
    """Generate HTML report"""
    env = Environment(loader=FileSystemLoader('templates'))
    template = env.get_template('report.html')

    report_data = {
        'title': '集成测试报告',
        'generated_at': datetime.now().strftime('%Y-%m-%d %H:%M:%S'),
        'search_results': load_k6_results(f'{results_dir}/search-results.json'),
        'sync_results': load_k6_results(f'{results_dir}/sync-results.json'),
    }

    html = template.render(**report_data)

    with open(output_file, 'w', encoding='utf-8') as f:
        f.write(html)

    print(f'Report generated: {output_file}')

if __name__ == '__main__':
    if len(sys.argv) < 2:
        print('Usage: python generate-report.py <results_dir>')
        sys.exit(1)

    results_dir = sys.argv[1]
    output_file = f'{results_dir}/report.html'
    generate_report(results_dir, output_file)
