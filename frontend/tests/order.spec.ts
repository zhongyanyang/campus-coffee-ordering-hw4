import { test, expect } from '@playwright/test'

test.beforeAll(async({request})=>{
  await expect.poll(async()=>{
    try{return (await request.get('/api/health')).ok()}catch{return false}
  },{timeout:30000,message:'Wait for the Spring Boot backend before testing the menu'}).toBeTruthy()
})

test('mobile order completes with local demo payment and unpaid order can be cancelled',async({page})=>{
  await page.goto('/')
  await expect(page.getByRole('heading',{name:'今天，想喝点什么？'})).toBeVisible()
  await expect(page.getByRole('button',{name:'红茶拿铁已售罄'})).toBeDisabled()
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth)).toBeTruthy()
  await page.screenshot({path:'../test-results/menu.png',fullPage:true})
  await page.getByRole('button',{name:'定制拿铁',exact:true}).click()
  await page.getByRole('button',{name:/大杯/}).click()
  await page.getByRole('button',{name:/燕麦奶/}).click()
  await expect(page.locator('.price-summary strong')).toHaveText('¥21.00')
  await page.screenshot({path:'../test-results/customize.png',fullPage:true})
  await page.getByRole('button',{name:'去支付'}).click()
  await expect(page.getByRole('heading',{name:'确认支付',exact:true})).toBeVisible()
  await expect(page.locator('.checkout-amount h2')).toHaveText('¥21.00')
  await page.reload()
  await expect(page.locator('.receipt h3')).toHaveText('拿铁')
  await expect(page.getByRole('button',{name:'模拟支付 ¥21.00'})).toBeDisabled()
  await expect(page.getByText('演示模式，不会产生真实扣款')).toBeVisible()
  await page.getByLabel('演示验证码',{exact:true}).fill('123456789012345678')
  await page.screenshot({path:'../test-results/payment.png',fullPage:true})
  await page.getByRole('button',{name:'模拟支付 ¥21.00'}).click()
  await expect(page.getByRole('heading',{name:'好咖啡，正在路上'})).toBeVisible()
  await page.waitForTimeout(300)
  await page.screenshot({path:'../test-results/payment-success.png',fullPage:true})
  await expect(page.getByRole('heading',{name:'咖啡好了，请取杯。'})).toBeVisible({timeout:15000})
  await page.waitForTimeout(300)
  await page.screenshot({path:'../test-results/demo-pickup.png',fullPage:true})
  await page.getByRole('button',{name:'返回首页'}).click()
  await page.getByRole('button',{name:'定制拿铁',exact:true}).click()
  await page.getByRole('button',{name:'去支付'}).click()
  await page.getByRole('button',{name:'取消订单',exact:true}).click()
  await expect(page.getByRole('heading',{name:'订单已取消'})).toBeVisible()
  await page.getByRole('button',{name:'返回首页'}).click()
  await expect(page.getByRole('heading',{name:'今天，想喝点什么？'})).toBeVisible()
})

test('touch targets remain inside viewport at 320px',async({page})=>{
  await page.setViewportSize({width:320,height:740})
  await page.goto('/customize/latte')
  await expect(page.getByRole('heading',{name:'拿铁',exact:true})).toBeVisible()
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth)).toBeTruthy()
  await expect(page.getByRole('button',{name:'去支付'})).toBeInViewport()
})

test('presentation of progress and pickup uses order events (browser fixture only)',async({page})=>{
  // HTTP fixtures validate views only; server business flow is covered by OrderFlowTest.
  const no='Cbrowserfixture0000000000001'
  const fixture={orderNo:no,item:{recipeId:'latte',recipeName:'拿铁',recipeVersion:1,size:'large',sizeLabel:'大杯',sweetness:'半糖',temperature:'热',extras:[],basePrice:1600,sizePrice:200,unitPrice:1800,quantity:1},totalFee:1800,state:'MAKING',message:'正在为你制作',createdAt:Date.now(),expiresAt:Date.now()+120000,pickup:'A3',progress:45,remainingSeconds:16,stage:'研磨与萃取',canPay:false,canCancel:false,paymentConfigured:true,demoPayment:true}
  await page.route('**/api/orders/'+no,route=>route.fulfill({json:fixture}))
  await page.route('**/api/orders/'+no+'/events',route=>route.fulfill({contentType:'text/event-stream',body:'event: order\ndata: '+JSON.stringify(fixture)+'\n\n'}))
  await page.goto('/order/'+no+'/progress')
  await expect(page.locator('.progress-circle-content strong')).toHaveText('45%')
  await page.screenshot({path:'../test-results/progress.png',fullPage:true})
  // Keep HTTP snapshot at 45%; an SSE update must independently update the view.
  const eventOnly={...fixture,progress:68,stage:'加奶与调味'}
  await page.unroute('**/api/orders/'+no+'/events')
  await page.route('**/api/orders/'+no+'/events',route=>route.fulfill({contentType:'text/event-stream',body:'event: order\ndata: '+JSON.stringify(eventOnly)+'\n\n'}))
  await expect(page.locator('.progress-circle-content strong')).toHaveText('68%',{timeout:7000})
  fixture.state='COMPLETED';fixture.progress=100;fixture.remainingSeconds=0;fixture.message='制作完成，请取走你的咖啡'
  await page.unroute('**/api/orders/'+no+'/events')
  await page.route('**/api/orders/'+no+'/events',route=>route.fulfill({contentType:'text/event-stream',body:'event: order\ndata: '+JSON.stringify(fixture)+'\n\n'}))
  await page.reload()
  await expect(page.getByRole('heading',{name:'咖啡好了，请取杯。'})).toBeVisible()
  await expect(page.locator('.pickup-ticket>strong')).toHaveText('A3')
  await page.screenshot({path:'../test-results/done.png',fullPage:true})
  await expect(page.getByRole('heading',{name:'今天，想喝点什么？'})).toBeVisible({timeout:12000})
})
