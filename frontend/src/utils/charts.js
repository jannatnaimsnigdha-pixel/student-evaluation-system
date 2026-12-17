export const chartColors = ['#2e5f8a', '#d7aa52', '#4e9a8f', '#9368b3', '#df7b63', '#7c9dbb']

export function statusChartOption(statusDistribution = []) {
  return {
    tooltip: { trigger: 'item' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: '#556779', fontSize: 12 }
    },
    series: [
      {
        type: 'pie',
        radius: ['48%', '72%'],
        center: ['50%', '44%'],
        padAngle: 2,
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: statusDistribution.map((item) => ({
          name: item.status.replaceAll('_', ' ').toLowerCase(),
          value: item.count
        })),
        color: chartColors
      }
    ]
  }
}

export function classAverageChartOption(classAverages = []) {
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 20, right: 20, top: 20, bottom: 26, containLabel: true },
    xAxis: {
      type: 'category',
      data: classAverages.map((item) => item.className),
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#d9e3ed' } },
      axisLabel: { color: '#6b7c8e', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#edf2f7', type: 'dashed' } },
      axisLabel: { color: '#8493a3' }
    },
    series: [
      {
        type: 'bar',
        barWidth: 32,
        data: classAverages.map((item) => Number(item.averageTotal || 0)),
        itemStyle: {
          borderRadius: [7, 7, 0, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: '#3d76a3' },
              { offset: 1, color: '#a7c3da' }
            ]
          }
        }
      }
    ]
  }
}
