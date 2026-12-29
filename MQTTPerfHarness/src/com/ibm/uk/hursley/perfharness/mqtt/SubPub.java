/********************************************************* {COPYRIGHT-TOP} ***
* Licensed Materials - Property of IBM
*
* IBM Performance Harness for Java Message Service
*
* (C) Copyright IBM Corp. 2005, 2007  All Rights Reserved.
*
* US Government Users Restricted Rights - Use, duplication, or
* disclosure restricted by GSA ADP Schedule Contract with IBM Corp.
********************************************************** {COPYRIGHT-END} **/

package com.ibm.uk.hursley.perfharness.mqtt;

import java.util.logging.Level;

import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;

import com.ibm.uk.hursley.perfharness.Config;
import com.ibm.uk.hursley.perfharness.Log;
import com.ibm.uk.hursley.perfharness.WorkerThread;

/**
 * @author ivansrib
 * Listen to a Topic A. For each received message publish reply to Topic B. 
 * Message count is per iteration (i.e. 1 receive & 1 send)
 */
public final class SubPub extends MqttWorkerThread 
						  implements WorkerThread.Paceable, MqttCallback
{
	@SuppressWarnings("unused")
	private static final String c = com.ibm.uk.hursley.perfharness.Copyright.COPYRIGHT;

	protected MqttMessage inMessage = null;
	protected MqttMessage outMessage = null;
	
	public SubPub(String name) {
		super(name);
	}

	public static void registerConfig() {
		Config.registerSelf( SubPub.class );
	} 
	
	@Override
	protected void buildMQTTResources() throws Exception {
    	
		super.buildMQTTResources();
		
		// destConsumer - topic to subscribe to
		if (destConsumer == null) {
			destConsumer = messageConnection.getTopic(destFactory
					.generateDestination(getThreadNum()));
			Log.logger.log(Level.FINE,
					"Associating client: {0} with topic: {1}", new Object[] {
							connid, destConsumer.getName() });
		}

		messageConnection.subscribe(destConsumer.getName(), qos);
		
		// destProducer - topic to publish to
		if (destProducer == null ) {
			String replyTopic = Config.parms.getString("rd");
        	destProducer = messageConnection.getTopic(replyTopic);
        	Log.logger.log(Level.FINE, 
        			"Associating client: {0} with topic: {1}", new Object[] {
        					connid, destProducer.getName() });
        }
        
        outMessage = new MqttMessage(msgFactory.createMessage( getName(), 0 ));
        outMessage.setQos(qos);
        outMessage.setRetained(false);
		
	}
	
	@Override
	protected void destroyMQTTResources(boolean reconnecting) {
    	if (messageConnection != null) {
    		if ( !reconnecting ) Log.logger.log(Level.FINE, "Closing consumer {0}",messageConnection );
    		try {
    			if (destConsumer != null && !cleansession) {
    				messageConnection.unsubscribe(destConsumer.getName());
    			}
    		} catch (MqttException e) {
    			// swallow
    		}
    		super.destroyMQTTResources(reconnecting);
    	}
    }
	
	@Override
	public void run() {
		run(this, this); // call superclass generic method telling it to pace
	}

	@Override
	public void messageArrived(String topic, MqttMessage message) throws Exception {
		inMessage = message;
		destProducer.publish( outMessage );
		incIterations();
	}

	@Override
	public boolean oneIteration() throws Exception {
		// empty
		return true;
	}

	@Override
	public void deliveryComplete(IMqttToken token) {
		// No-op
	}

	@Override
	public void disconnected(MqttDisconnectResponse disconnectResponse) {
		Log.logger.log(Level.FINE, "Disconnected from broker: {0}", disconnectResponse);
	}

	@Override
	public void mqttErrorOccurred(MqttException exception) {
		handleException(exception);
	}

	@Override
	public void connectComplete(boolean reconnect, String serverURI) {
		Log.logger.log(Level.FINE, "Connected to {0} (reconnect={1})", new Object[]{serverURI, reconnect});
	}

	@Override
	public void authPacketArrived(int reasonCode, MqttProperties properties) {
		// No-op
	}
}